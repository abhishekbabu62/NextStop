package com.nextstop.security;

import java.time.*;
import java.util.*;
import org.springframework.stereotype.Component;

@Component
public class LoginAttemptLimiter {
    private record Window(Instant started,int attempts){}
    private final LinkedHashMap<String,Window> attempts=new LinkedHashMap<>(128,.75f,true);
    public synchronized boolean allow(String key){Window w=attempts.get(key);if(w==null||w.started().plus(Duration.ofMinutes(15)).isBefore(Instant.now()))return true;return w.attempts()<10;}
    public synchronized void failed(String key){Window w=attempts.get(key);Instant now=Instant.now();if(w==null||w.started().plus(Duration.ofMinutes(15)).isBefore(now))attempts.put(key,new Window(now,1));else attempts.put(key,new Window(w.started(),w.attempts()+1));while(attempts.size()>10000)attempts.remove(attempts.keySet().iterator().next());}
    public synchronized void succeeded(String key){attempts.remove(key);}
}
