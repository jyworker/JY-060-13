package com.myweb.backend.consumer.utils;

import com.alibaba.fastjson.JSON;
import com.myweb.backend.pojo.ReplayData;
import com.myweb.backend.pojo.ReplayFrame;
import com.myweb.backend.utils.Oss;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.zip.GZIPOutputStream;

public class ReplaySampler {
    private final LinkedBlockingQueue<ReplayFrame> frameQueue = new LinkedBlockingQueue<>();
    private final ReplayData replayData;
    private volatile boolean running = true;
    private Thread consumerThread;

    public ReplaySampler(Integer playerAId, Integer playerBId, String difficulty, String gameMode, int[][] map) {
        this.replayData = new ReplayData();
        this.replayData.setGameId(UUID.randomUUID().toString().replace("-", ""));
        this.replayData.setStartTime(System.currentTimeMillis());
        this.replayData.setPlayerAId(playerAId);
        this.replayData.setPlayerBId(playerBId);
        this.replayData.setDifficulty(difficulty);
        this.replayData.setGameMode(gameMode);
        this.replayData.setMap(map);
        this.replayData.setFrames(new ArrayList<>());

        startConsumer();
    }

    private void startConsumer() {
        consumerThread = new Thread(() -> {
            while (running || !frameQueue.isEmpty()) {
                try {
                    ReplayFrame frame = frameQueue.poll(100, java.util.concurrent.TimeUnit.MILLISECONDS);
                    if (frame != null) {
                        replayData.getFrames().add(frame);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }, "replay-consumer-" + replayData.getGameId());
        consumerThread.start();
    }

    public void sample(String eventType, String eventData) {
        if (!running) return;
        ReplayFrame frame = new ReplayFrame(eventType, eventData);
        frameQueue.offer(frame);
    }

    public String finishAndSave(String loser) {
        running = false;
        try {
            if (consumerThread != null) {
                consumerThread.join(5000);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        replayData.setEndTime(System.currentTimeMillis());
        replayData.setLoser(loser);

        try {
            String jsonData = JSON.toJSONString(replayData);
            byte[] compressedData = compress(jsonData);
            return Oss.uploadReplayData(compressedData, replayData.getGameId());
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private byte[] compress(String data) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream(data.length());
        try (GZIPOutputStream gzip = new GZIPOutputStream(bos)) {
            gzip.write(data.getBytes(StandardCharsets.UTF_8));
        }
        return bos.toByteArray();
    }

    public String getGameId() {
        return replayData.getGameId();
    }

    public List<ReplayFrame> getFrames() {
        return new ArrayList<>(replayData.getFrames());
    }
}
