package com.peach.gateway.core.support;

import lombok.RequiredArgsConstructor;
import org.reactivestreams.Publisher;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

/**
 * 在网关聚合文档中提供语言选择，选择结果仅影响当前标签页的文档请求。
 *
 * @Author Peach
 * @Version 1.0.0
 * @CreateTime 2026/12/29 00:00
 */
@Component
@RequiredArgsConstructor
public class Knife4jLanguageFilter implements WebFilter {

    private static final String SELECTOR = """
            <script>
            (() => {
              const locales = [__LOCALES__];
              const key = 'peach.docs.locale';
              const selected = sessionStorage.getItem(key);
              const isDoc = url => {
                const target = new URL(url, location.href);
                return target.origin === location.origin && (target.pathname.includes('/v3/api-docs')
                    || target.pathname.endsWith('/swagger-resources'));
              };
              if (locales.includes(selected)) {
                const language = selected.replaceAll('_', '-');
                const open = XMLHttpRequest.prototype.open;
                XMLHttpRequest.prototype.open = function(method, url, ...args) {
                  open.call(this, method, url, ...args);
                  if (isDoc(url)) this.setRequestHeader('Accept-Language', language);
                };
                const fetch = window.fetch;
                window.fetch = function(input, options) {
                  if (!isDoc(input instanceof Request ? input.url : input)) return fetch(input, options);
                  const request = new Request(input, options);
                  request.headers.set('Accept-Language', language);
                  return fetch(request);
                };
              }
              window.addEventListener('load', () => {
                const select = document.createElement('select');
                select.setAttribute('aria-label', 'Documentation language');
                select.style.cssText = 'position:fixed;right:16px;bottom:16px;z-index:9999;padding:6px';
                select.add(new Option('Browser / 自动', ''));
                for (const locale of locales) select.add(new Option(locale, locale, false, locale === selected));
                select.onchange = () => {
                  sessionStorage.setItem(key, select.value);
                  location.reload();
                };
                document.body.appendChild(select);
              });
            })();
            </script>
            """;

    private final GatewayTranslations translations;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        boolean groups = "/v3/api-docs/swagger-config".equals(path) || "/api/v3/api-docs/swagger-config".equals(path)
                || "/swagger-resources".equals(path) || "/api/swagger-resources".equals(path);
        if (!groups && !"/doc.html".equals(path) && !"/api/doc.html".equals(path)) {
            return chain.filter(exchange);
        }
        var request = exchange.getRequest().mutate().headers(headers -> {
            headers.remove(HttpHeaders.IF_NONE_MATCH);
            headers.remove(HttpHeaders.IF_MODIFIED_SINCE);
            headers.remove(HttpHeaders.ACCEPT_ENCODING);
        }).build();
        var response = new ServerHttpResponseDecorator(exchange.getResponse()) {
            @Override
            public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {
                MediaType type = getHeaders().getContentType();
                MediaType expected = groups ? MediaType.APPLICATION_JSON : MediaType.TEXT_HTML;
                if (type == null || !expected.isCompatibleWith(type)) {
                    return super.writeWith(body);
                }
                return DataBufferUtils.join(body).flatMap(buffer -> {
                    byte[] original = new byte[buffer.readableByteCount()];
                    try {
                        buffer.read(original);
                    } finally {
                        DataBufferUtils.release(buffer);
                    }
                    Mono<byte[]> result = groups ? translations.documentGroups(original,
                            request.getHeaders().getFirst(HttpHeaders.ACCEPT_LANGUAGE))
                            : translations.documentLocales().map(locales -> {
                        String html = new String(original, StandardCharsets.UTF_8);
                        String codes = locales.stream().filter(code -> code.matches("[a-zA-Z0-9_-]{1,32}"))
                                .map(code -> "'" + code + "'").collect(Collectors.joining(","));
                        String script = SELECTOR.replace("__LOCALES__", codes);
                        return html.replaceFirst("(?i)<head[^>]*>", "$0" + script)
                                .getBytes(StandardCharsets.UTF_8);
                    });
                    return result.flatMap(data -> {
                        getHeaders().remove(HttpHeaders.ETAG);
                        getHeaders().setCacheControl("no-store");
                        getHeaders().setContentLength(data.length);
                        return super.writeWith(Mono.just(bufferFactory().wrap(data)));
                    });
                });
            }
        };
        return chain.filter(exchange.mutate().request(request).response(response).build());
    }
}
