package com.codeinsight.analyzer.ui;

import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.github.mvysny.kaributesting.v10.Routes;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.github.mvysny.kaributesting.v10.LocatorJ._get;
import static org.assertj.core.api.Assertions.assertThat;

class MainLayoutTest {
    @BeforeEach
    void setup() {
        MockVaadin.setup(new Routes().autoDiscoverViews("com.codeinsight.analyzer.ui"));
    }

    @AfterEach void tearDown() { MockVaadin.tearDown(); }

    @Test
    void rendersNavigation() {
        MainLayout layout = new MainLayout();
        UI.getCurrent().add(layout);
        SideNav nav = _get(layout, SideNav.class);
        assertThat(nav.getItems()).extracting(SideNavItem::getLabel)
                .contains("Analyze", "Runs", "Cache Status");
    }
}
