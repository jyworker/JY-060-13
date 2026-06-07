package com.myweb.backend.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ReplayData {
    private String gameId;
    private Long startTime;
    private Long endTime;
    private Integer playerAId;
    private Integer playerBId;
    private String difficulty;
    private String gameMode;
    private int[][] map;
    private List<ReplayFrame> frames;
    private String loser;
}
