package com.example.permit.verify.cache;

import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;

import com.example.permit.config.RootConfig;
import com.example.permit.config.WebConfig;

/** 既存のテストでよく見る形：設定を親クラスに書き、各テストクラスは継承するだけ。 */
@SpringJUnitWebConfig({ RootConfig.class, WebConfig.class })
abstract class AbstractRootWebTest {
}
