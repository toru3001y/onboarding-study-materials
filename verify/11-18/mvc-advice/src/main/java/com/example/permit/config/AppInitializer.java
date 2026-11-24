package com.example.permit.config;

import java.util.logging.Level;
import java.util.logging.Logger;

import javax.servlet.Filter;
import javax.servlet.ServletContext;
import javax.servlet.ServletException;

import org.springframework.web.filter.CharacterEncodingFilter;
import org.springframework.web.servlet.support.AbstractAnnotationConfigDispatcherServletInitializer;

import com.example.permit.trace.FailingFilter;
import com.example.permit.trace.TraceFilter;

/** permit-app と同じ形に、Servlet Filter を3つ足した。 */
public class AppInitializer extends AbstractAnnotationConfigDispatcherServletInitializer {

    /** 参照を保持しないと Logger が GC で回収され、設定が消えることがあるので static に持つ。 */
    private static final Logger DISPATCHER_LOGGER = Logger.getLogger("org.springframework.web.servlet.DispatcherServlet");

    @Override
    public void onStartup(ServletContext servletContext) throws ServletException {
        // 実測用：DispatcherServlet の debug ログ（JUL の FINE）を出す。Tomcat の conf/logging.properties は変えない。
        // 出力先は、Tomcat の設定にあるルートの ConsoleHandler（level = ALL）をそのまま使う
        DISPATCHER_LOGGER.setLevel(Level.FINE);
        super.onStartup(servletContext);
    }

    @Override
    protected Class<?>[] getRootConfigClasses() {
        return new Class<?>[] { RootConfig.class };
    }

    @Override
    protected Class<?>[] getServletConfigClasses() {
        return new Class<?>[] { WebConfig.class };
    }

    @Override
    protected String[] getServletMappings() {
        return new String[] { "/" };
    }

    /** 配列の順に、DispatcherServlet の前に入る。 */
    @Override
    protected Filter[] getServletFilters() {
        return new Filter[] { new TraceFilter(), new CharacterEncodingFilter("UTF-8", true), new FailingFilter() };
    }
}
