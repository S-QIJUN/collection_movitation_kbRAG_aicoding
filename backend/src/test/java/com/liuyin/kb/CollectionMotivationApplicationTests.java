package com.liuyin.kb;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.liuyin.kb.dto.SearchHit;
import com.liuyin.kb.dto.SearchResponse;
import com.liuyin.kb.dto.WhySavedRequest;
import com.liuyin.kb.service.AiGateway;
import com.liuyin.kb.service.SearchCandidate;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CollectionMotivationApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AiGateway aiGateway;

    @Test
    void fullCollectionFlow() throws Exception {
        when(aiGateway.isConfigured()).thenReturn(true);
        when(aiGateway.generateWhySaved(any(WhySavedRequest.class)))
                .thenReturn("面试前快速回忆 JVM 内存分区");

        mockMvc.perform(get("/api/tree"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.root.name").value("我的收藏"))
                .andExpect(jsonPath("$.root.nodeType").value("root"))
                .andExpect(jsonPath("$.stats.purposeCount").value(0));

        MvcResult purposeResult = mockMvc.perform(post("/api/purpose")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"面试准备\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nodeType").value("purpose"))
                .andReturn();
        long purposeId = readJson(purposeResult).path("id").asLong();

        MvcResult entryResult = mockMvc.perform(post("/api/entry")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "parentId", purposeId,
                                "title", "JVM 内存模型速记",
                                "description", "一张图讲清堆、栈和方法区",
                                "platform", "B站",
                                "url", "https://www.bilibili.com/video/BV1jvm",
                                "whySaved", "面试被问 JVM 内存分区时快速回忆"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nodeType").value("leaf"))
                .andExpect(jsonPath("$.entry.status").value("active"))
                .andReturn();
        JsonNode entryJson = readJson(entryResult);
        long nodeId = entryJson.path("id").asLong();
        long entryId = entryJson.path("entry").path("id").asLong();

        MvcResult invalidEntryResult = mockMvc.perform(post("/api/entry")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "parentId", purposeId,
                                "title", "过期面经",
                                "platform", "知乎",
                                "url", "https://www.zhihu.com/question/1",
                                "whySaved", "曾经想看的过期面经"))))
                .andExpect(status().isCreated())
                .andReturn();
        long invalidEntryId = readJson(invalidEntryResult).path("entry").path("id").asLong();

        mockMvc.perform(patch("/api/entry/{id}/status", invalidEntryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"invalid\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entry.status").value("invalid"));

        mockMvc.perform(post("/api/entry")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "parentId", purposeId,
                                "title", "动机超长",
                                "platform", "小红书",
                                "url", "https://example.com/long",
                                "whySaved", "超".repeat(51)))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mockMvc.perform(post("/api/entry")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "parentId", purposeId,
                                "title", "错误链接",
                                "platform", "小红书",
                                "url", "not-a-url",
                                "whySaved", "测试链接校验"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_URL"));

        when(aiGateway.rerank(anyString(), anyList())).thenAnswer(invocation -> {
            List<SearchCandidate> candidates = invocation.getArgument(1);
            SearchCandidate chosen = candidates.get(0);
            return new AiGateway.SearchDecision(
                    true,
                    chosen.entryId(),
                    "收藏动机直接对应面试复习场景",
                    "先看这条速记，再顺着它回忆内存分区。");
        });

        MvcResult searchResult = mockMvc.perform(post("/api/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"面试前想复习 JVM 内存模型\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matched").value(true))
                .andExpect(jsonPath("$.hit.nodeId").value(nodeId))
                .andExpect(jsonPath("$.hit.entryId").value(entryId))
                .andExpect(jsonPath("$.hit.purposeName").value("面试准备"))
                .andExpect(jsonPath("$.hit.path[0]").value("我的收藏"))
                .andExpect(jsonPath("$.hit.path[1]").value("面试准备"))
                .andExpect(jsonPath("$.hit.reason").value("收藏动机直接对应面试复习场景"))
                .andReturn();
        SearchResponse searchResponse = objectMapper.readValue(
                searchResult.getResponse().getContentAsByteArray(), SearchResponse.class);
        SearchHit hit = searchResponse.hit();
        assertThat(hit.answer()).contains("速记");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<SearchCandidate>> candidatesCaptor = ArgumentCaptor.forClass(List.class);
        verify(aiGateway).rerank(anyString(), candidatesCaptor.capture());
        assertThat(candidatesCaptor.getValue())
                .extracting(SearchCandidate::entryId)
                .containsExactly(entryId);

        mockMvc.perform(put("/api/entry/{id}", entryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "JVM 内存模型速记（更新）",
                                "description", "更新后的简介",
                                "platform", "B站",
                                "url", "https://www.bilibili.com/video/BV1jvm2",
                                "whySaved", "面试前十分钟复习 JVM 内存分区"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entry.title").value("JVM 内存模型速记（更新）"))
                .andExpect(jsonPath("$.entry.status").value("active"));

        mockMvc.perform(post("/api/ai/why-saved")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "JVM 内存模型速记",
                                "description", "面试复习",
                                "platform", "B站",
                                "purposeName", "面试准备"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.whySaved").value("面试前快速回忆 JVM 内存分区"));

        mockMvc.perform(put("/api/purpose/{id}", purposeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"求职面试\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("求职面试"));

        mockMvc.perform(put("/api/root")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"我的第二大脑\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("我的第二大脑"));

        mockMvc.perform(patch("/api/entry/{id}/status", entryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"invalid\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"还有什么能复习的？\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matched").value(false));
    }

    private JsonNode readJson(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsByteArray());
    }
}
