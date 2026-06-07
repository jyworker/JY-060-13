package com.myweb.backend.service.record.replay;

import com.alibaba.fastjson.JSONObject;

public interface ReplayService {
    JSONObject getReplayData(Integer recordId, Double speed) throws Exception;
}
