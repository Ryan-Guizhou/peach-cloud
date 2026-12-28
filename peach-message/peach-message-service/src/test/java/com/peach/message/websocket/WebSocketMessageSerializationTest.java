package com.peach.message.websocket;

import com.alibaba.fastjson.JSON;
import com.peach.message.dto.WebSocketMessageDTO;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证公告经过 Redis 消息编解码后仍保留机构和发布标识。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/13 13:40
 */
class WebSocketMessageSerializationTest {

    /**
     * 验证两次 JSON 编解码均保留客户端回查所需的发布和机构范围。
     */
    @Test
    void shouldRetainPublicationScopeThroughRedisAndClientSerialization() {
        var event = new WebSocketMessageDTO();
        event.setType("NOTICE_PUBLISHED");
        event.setPayload(Map.of("publicationId", "publication", "orgId", "organization"));

        var received = JSON.parseObject(JSON.toJSONString(event), WebSocketMessageDTO.class);
        assertThat(received.getPayload()).isEqualTo(Map.of("publicationId", "publication", "orgId", "organization"));
        var clientEvent = JSON.parseObject(JSON.toJSONString(received));
        assertThat(clientEvent.getJSONObject("payload").getString("publicationId")).isEqualTo("publication");
        assertThat(clientEvent.getJSONObject("payload").getString("orgId")).isEqualTo("organization");
    }
}
