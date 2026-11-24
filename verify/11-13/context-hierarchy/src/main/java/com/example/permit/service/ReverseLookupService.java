package com.example.permit.service;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import com.example.permit.web.ContextReportController;

/**
 * 実測用：プロファイル reverse のときだけ登録される。
 * Root Context の Bean から、Servlet Context の Controller を参照しようとする。
 */
@Service
@Profile("reverse")
public class ReverseLookupService {

    private final ContextReportController controller;

    public ReverseLookupService(ContextReportController controller) {
        this.controller = controller;
    }
}
