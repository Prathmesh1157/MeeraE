package com.meerae.filter;

import com.meerae.service.AuthService;
import com.meerae.service.EmailService;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/**
 * Seeds default Owner & Client accounts on Tomcat startup if the users table is empty.
 */
@WebListener
public class AppStartupListener implements ServletContextListener {
    @Override
    public void contextInitialized(ServletContextEvent sce) {
        new AuthService().seedDefaultAccountsIfEmpty();
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        EmailService.shutdown();
    }
}
