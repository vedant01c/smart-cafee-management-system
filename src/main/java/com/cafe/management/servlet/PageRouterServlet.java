package com.cafe.management.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(name = "PageRouterServlet", urlPatterns = {"/r/*"})
public class PageRouterServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String pathInfo = req.getPathInfo();
        if (pathInfo == null || pathInfo.equals("/")) {
            resp.sendRedirect(req.getContextPath() + "/");
            return;
        }

        // Support relative assets/ requests when browser URL is /r/{tenantSlug}/{page}
        int assetsIdx = pathInfo.indexOf("/assets/");
        if (assetsIdx != -1) {
            String assetPath = pathInfo.substring(assetsIdx);
            req.getRequestDispatcher(assetPath).forward(req, resp);
            return;
        }

        String[] parts = pathInfo.replaceAll("^/+", "").split("/");
        if (parts.length < 2) {
            resp.sendRedirect(req.getContextPath() + "/");
            return;
        }

        String section = parts[1].toLowerCase();
        String targetPage;
        switch (section) {
            case "table":
                targetPage = "/customer-order.html";
                break;
            case "bill":
                targetPage = "/customer-bill.html";
                break;
            case "dashboard":
                targetPage = "/manager-dashboard.html";
                break;
            case "admin":
                targetPage = "/manager-admin.html";
                break;
            default:
                targetPage = "/error.html";
                break;
        }

        req.getRequestDispatcher(targetPage).forward(req, resp);
    }
}
