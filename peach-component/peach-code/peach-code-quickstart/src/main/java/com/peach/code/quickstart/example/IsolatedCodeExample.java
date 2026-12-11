package com.peach.code.quickstart.example;

import com.peach.code.CodeGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 按类型分别发号，演示序列隔离：不同类型互不影响。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 17:55
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IsolatedCodeExample {

    private final CodeGenerator codeGenerator;

    /**
     * 为指定类型分配下一个编码。
     *
     * @param codeType 稳定业务类型
     * @return 本次分配的业务编码
     */
    public String next(String codeType) {
        String code = codeGenerator.next(codeType);
        log.info("isolated next, type={}, code={}", codeType, code);
        return code;
    }
}
