package com.codeinsight.analyzer.ui;

import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.Layout;

@Layout
public class MainLayout extends AppLayout {

    public MainLayout() {
        DrawerToggle toggle = new DrawerToggle();
        H1 title = new H1("CodeInsight Analyzer");
        title.getStyle().set("font-size", "var(--lumo-font-size-l)").set("margin", "0");
        addToNavbar(toggle, title);

        SideNav nav = new SideNav();
        nav.addItem(new SideNavItem("Analyze", AnalyzeView.class));
        nav.addItem(new SideNavItem("Runs", RunsView.class));
        nav.addItem(new SideNavItem("Cache Status", CacheStatusView.class));
        Scroller scroller = new Scroller(nav);
        addToDrawer(scroller);
    }
}
