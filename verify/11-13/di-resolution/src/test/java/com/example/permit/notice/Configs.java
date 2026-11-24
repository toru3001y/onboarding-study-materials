package com.example.permit.notice;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/** テストで組み合わせる設定クラス。 */
class Configs {

    @Configuration
    static class OneSender {
        @Bean
        MailNoticeSender mailNoticeSender() {
            return new MailNoticeSender();
        }
    }

    @Configuration
    static class TwoSenders {
        @Bean
        MailNoticeSender mailNoticeSender() {
            return new MailNoticeSender();
        }

        @Bean
        PostalNoticeSender postalNoticeSender() {
            return new PostalNoticeSender();
        }
    }

    @Configuration
    static class PrimaryMail {
        @Bean
        @Primary
        MailNoticeSender mailNoticeSender() {
            return new MailNoticeSender();
        }

        @Bean
        PostalNoticeSender postalNoticeSender() {
            return new PostalNoticeSender();
        }
    }

    /** mail に @Primary、postal に @Qualifier("postal") */
    @Configuration
    static class PrimaryMailAndQualifiedPostal {
        @Bean
        @Primary
        MailNoticeSender mailNoticeSender() {
            return new MailNoticeSender();
        }

        @Bean
        @Qualifier("postal")
        PostalNoticeSender postalNoticeSender() {
            return new PostalNoticeSender();
        }
    }

    /** @Primary を2つに付けてしまった */
    @Configuration
    static class TwoPrimaries {
        @Bean
        @Primary
        MailNoticeSender mailNoticeSender() {
            return new MailNoticeSender();
        }

        @Bean
        @Primary
        PostalNoticeSender postalNoticeSender() {
            return new PostalNoticeSender();
        }
    }
}
