package com.nextstop.dsa;

/** Hand-written integer min-heap used to assign the smallest free seat first. */
public final class MinHeap {
    private int[] items;
    private int size;
    public MinHeap(int capacity){items=new int[Math.max(1,capacity)];}
    public int size(){return size;} public boolean isEmpty(){return size==0;}
    public void insert(int value){if(size==items.length)grow();items[size]=value;siftUp(size++);}
    public int removeMin(){if(size==0)throw new IllegalStateException("No seats are available.");int result=items[0];items[0]=items[--size];if(size>0)siftDown(0);return result;}
    private void siftUp(int child){while(child>0){int parent=(child-1)/2;if(items[parent]<=items[child])break;swap(parent,child);child=parent;}}
    private void siftDown(int parent){while(true){int left=parent*2+1,right=left+1,smallest=parent;if(left<size&&items[left]<items[smallest])smallest=left;if(right<size&&items[right]<items[smallest])smallest=right;if(smallest==parent)return;swap(parent,smallest);parent=smallest;}}
    private void swap(int a,int b){int temp=items[a];items[a]=items[b];items[b]=temp;}
    private void grow(){int[] larger=new int[items.length*2];System.arraycopy(items,0,larger,0,size);items=larger;}
}
