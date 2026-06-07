package com.myweb.backend.service.impl.record.replay;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.myweb.backend.mapper.RecordMapper;
import com.myweb.backend.mapper.UserMapper;
import com.myweb.backend.pojo.Record;
import com.myweb.backend.pojo.ReplayData;
import com.myweb.backend.pojo.ReplayFrame;
import com.myweb.backend.pojo.User;
import com.myweb.backend.service.record.replay.ReplayService;
import com.myweb.backend.utils.Oss;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

@Service
public class ReplayServiceImpl implements ReplayService {

    @Autowired
    private RecordMapper recordMapper;

    @Autowired
    private UserMapper userMapper;

    @Override
    public JSONObject getReplayData(Integer recordId, Double speed) throws Exception {
        JSONObject resp = new JSONObject();

        Record record = recordMapper.selectById(recordId);
        if (record == null) {
            resp.put("error_message", "record not found");
            return resp;
        }

        String replayUrl = record.getReplayUrl();
        if (replayUrl == null || replayUrl.isEmpty()) {
            resp.put("error_message", "replay data not available");
            return resp;
        }

        String objectKey = extractObjectKeyFromUrl(replayUrl);
        if (objectKey == null) {
            resp.put("error_message", "invalid replay url");
            return resp;
        }

        byte[] compressedData = Oss.downloadReplayData(objectKey);
        String jsonData = decompress(compressedData);
        ReplayData replayData = JSON.parseObject(jsonData, ReplayData.class);

        if (speed != null && speed > 0 && speed != 1.0) {
            applySpeedMultiplier(replayData, speed);
        }

        resp.put("error_message", "success");
        resp.put("gameId", replayData.getGameId());
        resp.put("startTime", replayData.getStartTime());
        resp.put("endTime", replayData.getEndTime());
        resp.put("playerAId", replayData.getPlayerAId());
        resp.put("playerBId", replayData.getPlayerBId());
        resp.put("difficulty", replayData.getDifficulty());
        resp.put("gameMode", replayData.getGameMode());
        resp.put("map", replayData.getMap());
        resp.put("loser", replayData.getLoser());
        resp.put("speed", speed != null ? speed : 1.0);
        resp.put("frames", convertFramesToJson(replayData.getFrames()));

        User playerA = userMapper.selectById(replayData.getPlayerAId());
        User playerB = userMapper.selectById(replayData.getPlayerBId());
        if (playerA != null) {
            resp.put("playerAUsername", playerA.getUsername());
            resp.put("playerAPhoto", playerA.getPhoto());
        }
        if (playerB != null) {
            resp.put("playerBUsername", playerB.getUsername());
            resp.put("playerBPhoto", playerB.getPhoto());
        }

        return resp;
    }

    private String extractObjectKeyFromUrl(String url) {
        try {
            int startIdx = url.indexOf("replays/");
            if (startIdx != -1) {
                int endIdx = url.indexOf("?", startIdx);
                if (endIdx != -1) {
                    return url.substring(startIdx, endIdx);
                }
                return url.substring(startIdx);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private String decompress(byte[] compressedData) throws IOException {
        ByteArrayInputStream bis = new ByteArrayInputStream(compressedData);
        try (GZIPInputStream gis = new GZIPInputStream(bis);
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[1024];
            int len;
            while ((len = gis.read(buffer)) != -1) {
                bos.write(buffer, 0, len);
            }
            return bos.toString(StandardCharsets.UTF_8.name());
        }
    }

    private void applySpeedMultiplier(ReplayData replayData, double speed) {
        long startTime = replayData.getStartTime();
        List<ReplayFrame> frames = replayData.getFrames();
        for (ReplayFrame frame : frames) {
            long originalOffset = frame.getTimestamp() - startTime;
            long adjustedOffset = (long) (originalOffset / speed);
            frame.setTimestamp(startTime + adjustedOffset);
        }
        long originalDuration = replayData.getEndTime() - startTime;
        long adjustedDuration = (long) (originalDuration / speed);
        replayData.setEndTime(startTime + adjustedDuration);
    }

    private List<JSONObject> convertFramesToJson(List<ReplayFrame> frames) {
        List<JSONObject> result = new ArrayList<>();
        for (ReplayFrame frame : frames) {
            JSONObject item = new JSONObject();
            item.put("timestamp", frame.getTimestamp());
            item.put("eventType", frame.getEventType());
            item.put("eventData", JSON.parse(frame.getEventData()));
            result.add(item);
        }
        return result;
    }
}
