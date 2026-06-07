package com.myweb.backend.controller.record.replay;

import com.alibaba.fastjson.JSONObject;
import com.myweb.backend.consumer.WebSocketServer;
import com.myweb.backend.consumer.utils.JwtAuthentication;
import com.myweb.backend.consumer.utils.ReplaySampler;
import com.myweb.backend.mapper.UserMapper;
import com.myweb.backend.pojo.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
public class FinishReplayController {

    @Autowired
    private UserMapper userMapper;

    @PostMapping("/api/record/replay/finish/")
    public Map<String, String> finishReplay(@RequestParam Map<String, String> map) {
        Map<String, String> resp = new HashMap<>();

        String token = map.get("token");
        Integer userId = null;
        try {
            userId = JwtAuthentication.getUserId(token);
        } catch (Exception e) {
            resp.put("error_message", "invalid token");
            return resp;
        }

        User user = userMapper.selectById(userId);
        if (user == null) {
            resp.put("error_message", "user not found");
            return resp;
        }

        String gameId = map.get("gameId");
        String loser = map.get("loser");

        if (gameId == null || gameId.isEmpty()) {
            resp.put("error_message", "gameId is required");
            return resp;
        }

        ReplaySampler sampler = WebSocketServer.replaySamplers.get(gameId);
        if (sampler == null) {
            resp.put("error_message", "sampler not found for game: " + gameId);
            return resp;
        }

        String replayUrl = sampler.finishAndSave(loser);
        WebSocketServer.replaySamplers.remove(gameId);

        if (replayUrl == null) {
            resp.put("error_message", "failed to save replay");
            return resp;
        }

        resp.put("error_message", "success");
        resp.put("replayUrl", replayUrl);
        return resp;
    }
}
