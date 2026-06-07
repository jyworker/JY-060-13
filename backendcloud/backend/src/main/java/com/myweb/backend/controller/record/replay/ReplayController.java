package com.myweb.backend.controller.record.replay;

import com.alibaba.fastjson.JSONObject;
import com.myweb.backend.consumer.utils.JwtAuthentication;
import com.myweb.backend.mapper.RecordMapper;
import com.myweb.backend.mapper.UserMapper;
import com.myweb.backend.pojo.Record;
import com.myweb.backend.pojo.User;
import com.myweb.backend.service.record.replay.ReplayService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
public class ReplayController {

    @Autowired
    private ReplayService replayService;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private RecordMapper recordMapper;

    @GetMapping("/api/record/replay/{recordId}")
    public JSONObject getReplay(
            @PathVariable Integer recordId,
            @RequestParam(value = "speed", required = false, defaultValue = "1.0") Double speed,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        JSONObject resp = new JSONObject();

        Integer userId = authenticateUser(authHeader);
        if (userId == null) {
            resp.put("error_message", "unauthorized");
            return resp;
        }

        Record record = recordMapper.selectById(recordId);
        if (record == null) {
            resp.put("error_message", "record not found");
            return resp;
        }

        User user = userMapper.selectById(userId);
        if (user == null) {
            resp.put("error_message", "user not found");
            return resp;
        }

        if (!hasPermission(user, record)) {
            resp.put("error_message", "permission denied");
            return resp;
        }

        try {
            return replayService.getReplayData(recordId, speed);
        } catch (Exception e) {
            e.printStackTrace();
            resp.put("error_message", "internal error: " + e.getMessage());
            return resp;
        }
    }

    private Integer authenticateUser(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        String token = authHeader.substring(7);
        try {
            return JwtAuthentication.getUserId(token);
        } catch (Exception e) {
            return null;
        }
    }

    private boolean hasPermission(User user, Record record) {
        if ("admin".equals(user.getPhoto())) {
            return true;
        }
        String username = user.getUsername();
        return username.equals(record.getUsername()) || username.equals(record.getFriendUsername());
    }
}
