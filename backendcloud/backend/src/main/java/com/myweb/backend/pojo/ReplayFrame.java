package com.myweb.backend.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ReplayFrame {
    private Long timestamp;
    private String eventType;
    private String eventData;

    public ReplayFrame(String eventType, String eventData) {
        this.timestamp = System.currentTimeMillis();
        this.eventType = eventType;
        this.eventData = eventData;
    }
}
