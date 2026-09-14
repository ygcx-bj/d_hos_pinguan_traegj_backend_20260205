package com.trae.pinguan.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trae.pinguan.domain.entity.Competition;
import com.trae.pinguan.domain.entity.UserAccount;
import com.trae.pinguan.domain.enums.RoleType;
import com.trae.pinguan.service.CompetitionService;
import com.trae.pinguan.service.JwtService;
import com.trae.pinguan.service.UserService;
import com.trae.pinguan.web.dto.ApiResponse;
import com.trae.pinguan.web.dto.LoginResponse;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

@RestController
@RequiredArgsConstructor
public class InternalUaController {
    private static final List<String> ACTIVE_NOTICE_KEYS = Arrays.asList("BOOK", "INTERVIEW", "FINAL");

    private final UserService userService;
    private final JwtService jwtService;
    private final CompetitionService competitionService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${ua.internal-token:ua-internal-dev-token}")
    private String internalToken;
    @Value("${ua.verify-url:http://localhost:8087/api/sso/verify}")
    private String verifyUrl;
    @Value("${ua.system-code:PGDS}")
    private String systemCode;

    @PostMapping("/api/internal/ua/provision")
    public Map<String, Object> provision(@RequestHeader(value = "X-Internal-Token", required = false) String token,
                                         @RequestBody ProvisionReq req) {
        try {
            return doProvision(token, req);
        } catch (IllegalArgumentException e) {
            Map<String, Object> res = new HashMap<>();
            res.put("success", false);
            res.put("message", e.getMessage());
            return res;
        }
    }

    private Map<String, Object> doProvision(String token, ProvisionReq req) {
        if (!internalToken.equals(token)) {
            throw new IllegalArgumentException("内部调用未授权");
        }
        if (!StringUtils.hasText(req.getPhone()) || !StringUtils.hasText(req.getPassword())
                || !StringUtils.hasText(req.getPrimaryRoleCode()) || !StringUtils.hasText(req.getRealName())) {
            throw new IllegalArgumentException("缺少开通账号必要字段");
        }
        RoleType role;
        try {
            role = RoleType.valueOf(req.getPrimaryRoleCode().trim());
        } catch (Exception e) {
            throw new IllegalArgumentException("不支持的角色: " + req.getPrimaryRoleCode());
        }
        UserAccount user = userService.provisionFromUa(
                req.getPhone().trim(),
                req.getPassword(),
                req.getRealName().trim(),
                role,
                readLong(req.getOrgPayload(), "institutionId"),
                readText(req.getOrgPayload(), "title"),
                readText(req.getOrgPayload(), "expertBackground"));
        Map<String, Object> res = new HashMap<>();
        res.put("success", true);
        res.put("externalUserId", String.valueOf(user.getId()));
        return res;
    }

    @PostMapping("/api/auth/sso/exchange")
    public ApiResponse<LoginResponse> exchange(@RequestBody ExchangeReq req) {
        try {
            Map<String, Object> payload = verify(req.getTicket());
            UserAccount user = userService.loginByPhone(String.valueOf(payload.get("phone")));
            return ApiResponse.ok(buildLoginResponse(user));
        } catch (IllegalArgumentException e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    private LoginResponse buildLoginResponse(UserAccount user) {
        Optional<Competition> latestCompetition = competitionService.getCurrent();
        List<String> pendingKeys = null;
        if (RoleType.REVIEWER.equals(user.getRole())) {
            pendingKeys = userService.getPendingNoticeKeys(user.getId(), ACTIVE_NOTICE_KEYS);
        }
        return new LoginResponse(
                user.getId(),
                user.getPhone(),
                user.getName(),
                user.getTitle(),
                user.getRole(),
                user.getInstitution() == null ? null : user.getInstitution().getId(),
                user.getInstitution() == null ? null : user.getInstitution().getName(),
                user.getInstitution() == null ? null : user.getInstitution().getCode(),
                user.getInstitution() == null ? null : user.getInstitution().getUscc(),
                user.getExpertBackground(),
                jwtService.generateToken(user),
                latestCompetition.map(Competition::getId).orElse(null),
                latestCompetition.map(Competition::getName).orElse(null),
                user.getNoticeConfirmedAt() != null,
                pendingKeys
        );
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> verify(String ticket) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        Map<String, String> body = new HashMap<>();
        body.put("ticket", ticket);
        body.put("systemCode", systemCode);
        ResponseEntity<Map> res = restTemplate.postForEntity(verifyUrl, new HttpEntity<>(body, headers), Map.class);
        Map<?, ?> raw = res.getBody();
        if (raw == null || !Boolean.TRUE.equals(raw.get("success"))) {
            throw new IllegalArgumentException(raw == null ? "ticket 校验失败" : String.valueOf(raw.get("message")));
        }
        Object data = raw.get("data");
        if (!(data instanceof Map)) {
            throw new IllegalArgumentException("ticket 无用户信息");
        }
        return (Map<String, Object>) data;
    }

    private Long readLong(String json, String field) {
        String text = readText(json, field);
        if (!StringUtils.hasText(text)) {
            return null;
        }
        try {
            return Long.valueOf(text);
        } catch (Exception e) {
            return null;
        }
    }

    private String readText(String json, String field) {
        if (!StringUtils.hasText(json)) {
            return null;
        }
        try {
            JsonNode node = objectMapper.readTree(json).get(field);
            return node == null || node.isNull() ? null : node.asText();
        } catch (Exception e) {
            return null;
        }
    }

    @Data
    public static class ProvisionReq {
        private String phone;
        private String password;
        private String realName;
        private String primaryRoleCode;
        private String orgPayload;
    }

    @Data
    public static class ExchangeReq {
        private String ticket;
    }
}
