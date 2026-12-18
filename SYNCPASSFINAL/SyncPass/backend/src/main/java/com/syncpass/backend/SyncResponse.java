package com.syncpass.backend;

public class SyncResponse {
    public int recibidos;
    public long serverTime;

    public SyncResponse(int recibidos, long serverTime) {
        this.recibidos = recibidos;
        this.serverTime = serverTime;
    }
}
