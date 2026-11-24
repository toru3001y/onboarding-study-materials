package com.example.permit.service;

/** メールを送る外部の仕組み。実測では実装を作らない（missing-bean で Bean がないことを見せる）。 */
public interface MailGateway {

    void send(String to, String body);
}
