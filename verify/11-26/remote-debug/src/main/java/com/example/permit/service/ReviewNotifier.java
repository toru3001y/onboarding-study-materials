package com.example.permit.service;

/** 審査予定を担当者に知らせる。missing-bean のプロファイルでだけ Bean になる（StartupFailureConfig）。 */
public class ReviewNotifier {

    private final MailGateway mailGateway;

    public ReviewNotifier(MailGateway mailGateway) {
        this.mailGateway = mailGateway;
    }

    public void notify(String reviewerId, String message) {
        mailGateway.send(reviewerId, message);
    }
}
