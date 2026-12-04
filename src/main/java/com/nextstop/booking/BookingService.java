package com.nextstop.booking;

import com.nextstop.admin.AdminAudit;
import com.nextstop.admin.AdminAuditRepository;
import com.nextstop.auth.AccountDeliveryService;
import com.nextstop.dsa.MinHeap;
import com.nextstop.dsa.TicketQueue;
import com.nextstop.rail.Train;
import com.nextstop.rail.TrainRepository;
import com.nextstop.rail.TravelClass;
import com.nextstop.rail.TravelClassRepository;
import com.nextstop.user.AppUser;
import com.nextstop.user.Role;
import com.nextstop.user.UserRepository;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BookingService {
    private static final ZoneId RAILWAY_ZONE = ZoneId.of("Asia/Kolkata");
    private final BookingRepository bookings;
    private final TrainRepository trains;
    private final TravelClassRepository classes;
    private final UserRepository users;
    private final CancellationRepository cancellations;
    private final AdminAuditRepository audits;
    private final AccountDeliveryService delivery;
    private final Random random = new java.security.SecureRandom();

    public BookingService(BookingRepository b, TrainRepository t, TravelClassRepository c, UserRepository u,
                          CancellationRepository cr, AdminAuditRepository a, AccountDeliveryService d) {
        bookings=b; trains=t; classes=c; users=u; cancellations=cr; audits=a; delivery=d;
    }

    @Transactional
    public BookingView book(BookingRequest r,String username) {
        AppUser customer=user(username);
        Train train=trains.lockById(r.trainNo()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Train not found."));
        if(!train.isActive() || "cancelled".equalsIgnoreCase(train.getStatusType()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"This train is not accepting bookings.");
        if(!train.getServiceDate().equals(r.journeyDate()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"This train is scheduled for a different journey date.");
        if(r.journeyDate().isBefore(LocalDate.now(RAILWAY_ZONE)))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Journey date must be today or later.");
        LocalDateTime departure=LocalDateTime.of(r.journeyDate(),train.getDepartureTime());
        ZonedDateTime cutoff=departure.atZone(RAILWAY_ZONE).minusHours(1);
        if(!ZonedDateTime.now(RAILWAY_ZONE).isBefore(cutoff))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Bookings close one hour before this train departs.");
        TravelClass travel=classes.findByTrainTrainNoAndCodeIgnoreCase(train.getTrainNo(),r.classCode())
                .orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Select a valid travel class."));
        String normalizedName=normalize(r.passengerName());
        String normalizedPhone=normalizePhone(r.passengerPhone());
        List<Booking> sameJourney=bookings.findByTrainTrainNoAndJourneyDateAndStatusIn(train.getTrainNo(),r.journeyDate(),List.of(BookingStatus.CONFIRMED,BookingStatus.WAITING));
        boolean duplicate=sameJourney.stream().anyMatch(b->normalize(b.getPassengerName()).equals(normalizedName)
                && b.getPassengerAge()==r.passengerAge()
                && normalize(b.getPassengerGender()).equals(normalize(r.passengerGender()))
                && normalizePhone(b.getPassengerPhone()).equals(normalizedPhone));
        if(duplicate) throw new ResponseStatusException(HttpStatus.CONFLICT,"This passenger already has an active booking on this train for that date.");

        List<Booking> occupied=bookings.confirmedFor(train.getTrainNo(),r.journeyDate(),travel.getCode());
        boolean[] used=new boolean[travel.getTotalSeats()+1];
        for(Booking b:occupied)if(b.getSeatNo()!=null&&b.getSeatNo()<=travel.getTotalSeats())used[b.getSeatNo()]=true;
        MinHeap free=new MinHeap(travel.getTotalSeats());
        for(int seat=1;seat<=travel.getTotalSeats();seat++)if(!used[seat])free.insert(seat);
        Integer seat=free.isEmpty()?null:free.removeMin();
        BookingStatus status=seat==null?BookingStatus.WAITING:BookingStatus.CONFIRMED;
        Booking saved=bookings.saveAndFlush(new Booking(newPnr(),customer,train,r.journeyDate(),travel.getCode(),seat,
                r.passengerName().trim(),r.passengerAge(),r.passengerGender().trim(),normalizedPhone,travel.getFareMinor(),status));
        delivery.email(customer.getEmail(),"NextStop booking confirmation — "+saved.getPnr(),
                "Your booking has been recorded.\nPNR: "+saved.getPnr()+"\nTrain: "+train.getName()+" ("+train.getTrainNo()+")\nRoute: "+train.getSource()+" to "+train.getDestination()+"\nJourney date: "+saved.getJourneyDate()+"\nClass: "+saved.getClassCode()+"\nStatus: "+saved.getStatus()+"\nFare recorded: "+money(saved.getFareMinor())+"\n\nThis application records bookings; it does not collect or transfer payments.");
        return BookingView.from(saved);
    }

    @Transactional(readOnly=true) public List<BookingView> mine(String username){return bookings.findByCustomerIdOrderByCreatedAtDesc(user(username).getId()).stream().map(BookingView::from).toList();}
    @Transactional(readOnly=true) public BookingView findMine(String pnr,String username){return BookingView.from(bookings.findByPnrIgnoreCaseAndCustomerId(pnr,user(username).getId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Booking not found.")));}
    @Transactional public Map<String,Object> cancelMine(String pnr,String username){AppUser actor=user(username);Booking first=bookings.findByPnrIgnoreCaseAndCustomerId(pnr,actor.getId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Booking not found."));trains.lockById(first.getTrain().getTrainNo()).orElseThrow();Booking b=bookings.findLockedByPnrIgnoreCaseAndCustomerId(pnr,actor.getId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Booking not found."));return cancel(b,actor,false,"CUSTOMER",true);}
    @Transactional public Map<String,Object> cancelAdmin(String pnr,String username){AppUser actor=user(username);Booking first=bookings.findByPnrIgnoreCase(pnr).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Booking not found."));trains.lockById(first.getTrain().getTrainNo()).orElseThrow();Booking b=bookings.findLockedByPnrIgnoreCase(pnr).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Booking not found."));return cancel(b,actor,false,"ADMIN",true);}

    @Transactional public Map<String,Object> cancelSelectedTrain(int trainNo,String username){
        AppUser actor=user(username);Train train=trains.lockById(trainNo).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Train not found."));
        List<Booking> active=bookings.findLockedByTrainAndStatusIn(trainNo,List.of(BookingStatus.CONFIRMED,BookingStatus.WAITING));
        List<Map<String,Object>> results=new ArrayList<>();long total=0;
        for(Booking booking:active){Map<String,Object> result=cancel(booking,actor,false,"ADMIN",false);results.add(result);total+=(long)result.get("refundMinor");}
        audits.save(new AdminAudit(actor,"TRAIN_BOOKINGS_CANCELLED","TRAIN",String.valueOf(trainNo),"Cancelled "+results.size()+" bookings; calculated refunds minor units="+total));
        return Map.of("trainNo",trainNo,"trainName",train.getName(),"count",results.size(),"refundTotalMinor",total,"refunds",results,"note","Refunds are recorded as pending. A payment provider is not connected.");
    }

    @Transactional public Map<String,Object> cancelAllForCancelledTrain(int trainNo,String username){
        AppUser actor=user(username);List<Booking> active=bookings.findLockedByTrainAndStatusIn(trainNo,List.of(BookingStatus.CONFIRMED,BookingStatus.WAITING));
        List<Map<String,Object>> results=new ArrayList<>();long total=0;
        for(Booking booking:active){Map<String,Object> result=cancel(booking,actor,true,"TRAIN_CANCELLED",false);results.add(result);total+=(long)result.get("refundMinor");}
        audits.save(new AdminAudit(actor,"TRAIN_CANCELLED_REFUNDS","TRAIN",String.valueOf(trainNo),"Full refunds calculated for "+results.size()+" bookings; minor units="+total));
        return Map.of("trainNo",trainNo,"count",results.size(),"refundTotalMinor",total,"refunds",results,"note","Full refunds are recorded as pending. A payment provider is not connected.");
    }

    private Map<String,Object> cancel(Booking b,AppUser actor,boolean trainCancelled,String reason,boolean promoteWaiting){
        Train train=trains.lockById(b.getTrain().getTrainNo()).orElseThrow();
        if(b.getStatus()==BookingStatus.CANCELLED)throw new ResponseStatusException(HttpStatus.CONFLICT,"This booking is already cancelled.");
        Refund refund=refundFor(b,train,trainCancelled);
        boolean wasConfirmed=b.getStatus()==BookingStatus.CONFIRMED;Integer freed=b.getSeatNo();b.cancel();bookings.saveAndFlush(b);
        Booking promoted=null;
        if(promoteWaiting&&wasConfirmed&&freed!=null){List<Booking> waiting=bookings.findByTrainTrainNoAndJourneyDateAndClassCodeAndStatusOrderByCreatedAtAscIdAsc(train.getTrainNo(),b.getJourneyDate(),b.getClassCode(),BookingStatus.WAITING);TicketQueue<Booking> queue=new TicketQueue<>();waiting.forEach(queue::enqueue);promoted=queue.dequeue();if(promoted!=null){promoted.confirm(freed);bookings.save(promoted);}}
        CancellationRecord record=cancellations.save(new CancellationRecord(b,actor,refund.amountMinor(),refund.percent(),"NOT_DUE".equals(refund.status())?"NOT_DUE":"PENDING",reason,promoted));
        if(actor.getRole()!=Role.CUSTOMER)audits.save(new AdminAudit(actor,"BOOKING_CANCELLED","BOOKING",b.getPnr(),"Refund rate="+refund.percent()+"%; calculated minor units="+refund.amountMinor()));
        delivery.email(b.getCustomer().getEmail(),"NextStop cancellation — "+b.getPnr(),
                "Your booking "+b.getPnr()+" has been cancelled.\nTrain: "+train.getName()+" ("+train.getTrainNo()+")\nJourney date: "+b.getJourneyDate()+"\nFare recorded: "+money(b.getFareMinor())+"\nRefund rate: "+refund.percent()+"%\nCalculated refund: "+money(refund.amountMinor())+"\nRefund status: "+record.getRefundStatus()+"\n\nThis app calculates and records refunds. A payment provider is not connected, so no money has been transferred.");
        Map<String,Object> result=new LinkedHashMap<>();result.put("booking",BookingView.from(b));result.put("refundMinor",refund.amountMinor());result.put("refundPercent",refund.percent());result.put("refundStatus",record.getRefundStatus());result.put("refundId",record.getId());result.put("refundExplanation",refund.explanation());result.put("promoted",promoted==null?Map.of():BookingView.from(promoted));return result;
    }

    private Refund refundFor(Booking b,Train t,boolean trainCancelled){
        if(trainCancelled||"cancelled".equalsIgnoreCase(t.getStatusType()))return new Refund(100,b.getFareMinor(),"PENDING","Train cancelled: full refund calculated.");
        ZonedDateTime departure=LocalDateTime.of(b.getJourneyDate(),t.getDepartureTime()).atZone(RAILWAY_ZONE);
        Duration remaining=Duration.between(ZonedDateTime.now(RAILWAY_ZONE),departure);
        if(remaining.isNegative()||remaining.isZero())return new Refund(0,0,"NOT_DUE","Train has departed: no refund is due.");
        long seconds=remaining.getSeconds();int percent=seconds>=21600?90:seconds>=18000?80:seconds>=14400?70:seconds>=10800?60:seconds>=7200?50:seconds>=3600?40:30;
        long amount=Math.round(b.getFareMinor()*percent/100.0);
        return new Refund(percent,amount,"PENDING",percent+"% refund based on time remaining before departure.");
    }

    @Transactional(readOnly=true) public List<BookingView> all(){return bookings.findAll().stream().sorted(Comparator.comparing(Booking::getCreatedAt).reversed()).map(BookingView::from).toList();}
    @Transactional(readOnly=true) public List<Map<String,Object>> cancellations(){return cancellations.findTop200ByOrderByCancelledAtDesc().stream().map(r->{Map<String,Object> m=new LinkedHashMap<>();m.put("id",r.getId());m.put("pnr",r.getBooking().getPnr());m.put("passengerName",r.getBooking().getPassengerName());m.put("trainNo",r.getBooking().getTrain().getTrainNo());m.put("trainName",r.getBooking().getTrain().getName());m.put("journeyDate",r.getBooking().getJourneyDate());m.put("fareMinor",r.getBooking().getFareMinor());m.put("refundPercent",r.getRefundPercent());m.put("refundMinor",r.getRefundMinor());m.put("refundStatus",r.getRefundStatus());m.put("reason",r.getCancellationReason());m.put("cancelledAt",r.getCancelledAt());return m;}).toList();}
    @Transactional public Map<String,Object> updateRefundStatus(long id,String status,String username){AppUser actor=user(username);CancellationRecord r=cancellations.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Refund record not found."));if(!Set.of("INITIATED","COMPLETED").contains(status))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Refund status must be INITIATED or COMPLETED.");if(r.getRefundMinor()==0)throw new ResponseStatusException(HttpStatus.CONFLICT,"No refund amount is due.");r.updateRefundStatus(status);audits.save(new AdminAudit(actor,"REFUND_STATUS_"+status,"REFUND",String.valueOf(id),"Calculated refund minor units="+r.getRefundMinor()));return Map.of("id",id,"status",status,"refundMinor",r.getRefundMinor(),"note","This is an internal record. It does not transfer money.");}

    private AppUser user(String username){return users.findByUsernameIgnoreCase(username).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Sign in required."));}
    private String newPnr(){String alphabet="ABCDEFGHJKLMNPQRSTUVWXYZ23456789";for(int tries=0;tries<10;tries++){StringBuilder b=new StringBuilder("NST-");for(int i=0;i<8;i++)b.append(alphabet.charAt(random.nextInt(alphabet.length())));String p=b.toString();if(!bookings.existsByPnr(p))return p;}throw new IllegalStateException("Could not allocate a booking reference.");}
    private static String normalize(String value){return value==null?"":value.trim().replaceAll("\\s+"," ").toLowerCase(Locale.ROOT);}
    private static String normalizePhone(String value){return value==null?"":value.replaceAll("[^0-9]","");}
    private static String money(long minor){return "₹"+String.format(Locale.ROOT,"%.2f",minor/100.0);}
    private record Refund(int percent,long amountMinor,String status,String explanation){}
}
