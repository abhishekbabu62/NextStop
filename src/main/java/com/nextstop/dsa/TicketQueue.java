package com.nextstop.dsa;

/** Hand-written linked FIFO queue used to promote the oldest waiting booking. */
public final class TicketQueue<T> {
    private static final class Node<T>{final T value;Node<T> next;Node(T value){this.value=value;}}
    private Node<T> front,rear; private int size;
    public void enqueue(T value){Node<T> node=new Node<>(value);if(rear==null)front=rear=node;else{rear.next=node;rear=node;}size++;}
    public T dequeue(){if(front==null)return null;T value=front.value;front=front.next;if(front==null)rear=null;size--;return value;}
    public int size(){return size;} public boolean isEmpty(){return size==0;}
}
