package com.myweb.backend.utils;

import com.aliyun.oss.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;

public class Oss {

    private static final String ENDPOINT = "oss-cn-nanjing.aliyuncs.com";
    private static final String ACCESS_KEY_ID = "System.getenv("OSS_ACCESS_KEY_ID")";
    private static final String ACCESS_KEY_SECRET = "System.getenv("OSS_ACCESS_KEY_SECRET")";
    private static final String BUCKET_NAME = "workimages-ly";
    private static final String REPLAY_FOLDER = "replays/";

    public static String getFileUrl(MultipartFile fileupload) throws OSSException, ClientException, IOException {
        String suffix =getSuffix(fileupload);
        OSSClient ossClient = new OSSClient(ENDPOINT, ACCESS_KEY_ID, ACCESS_KEY_SECRET);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddhhmmss");
        String dateString = sdf.format(new Date()) + "."+suffix;
        ossClient.putObject(BUCKET_NAME, dateString, new ByteArrayInputStream(fileupload.getBytes()));
        Date expiration = new Date(new Date().getTime() + 3600L * 1000 * 24 * 365 * 100);
        URL url = ossClient.generatePresignedUrl(BUCKET_NAME, dateString, expiration);
        ossClient.shutdown();
        return url.toString();
    }

    public static String uploadReplayData(byte[] data, String gameId) throws OSSException, ClientException {
        OSSClient ossClient = new OSSClient(ENDPOINT, ACCESS_KEY_ID, ACCESS_KEY_SECRET);
        String objectKey = REPLAY_FOLDER + gameId + ".gz";
        ossClient.putObject(BUCKET_NAME, objectKey, new ByteArrayInputStream(data));
        Date expiration = new Date(new Date().getTime() + 3600L * 1000 * 24 * 365 * 100);
        URL url = ossClient.generatePresignedUrl(BUCKET_NAME, objectKey, expiration);
        ossClient.shutdown();
        return url.toString();
    }

    public static byte[] downloadReplayData(String objectKey) throws OSSException, ClientException, IOException {
        OSSClient ossClient = new OSSClient(ENDPOINT, ACCESS_KEY_ID, ACCESS_KEY_SECRET);
        try {
            com.aliyun.oss.model.OSSObject ossObject = ossClient.getObject(BUCKET_NAME, objectKey);
            try (java.io.InputStream inputStream = ossObject.getObjectContent()) {
                return inputStream.readAllBytes();
            }
        } finally {
            ossClient.shutdown();
        }
    }

    public static String getSuffix(MultipartFile fileupload){
        String originalFilename = fileupload.getOriginalFilename();
        String suffix = originalFilename.substring(originalFilename.lastIndexOf(".") + 1);
        System.out.println(suffix);
        return suffix;
    }

}
