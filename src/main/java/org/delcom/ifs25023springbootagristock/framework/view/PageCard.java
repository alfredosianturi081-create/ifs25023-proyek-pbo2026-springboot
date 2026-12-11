package org.delcom.ifs25023springbootagristock.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

/** Kartu konten halaman agar tampilan konsisten. */
final class PageCard {

    private PageCard() {
    }

    static Div wrap(Component... content) {
        VerticalLayout body = new VerticalLayout(content);
        body.setPadding(false);
        body.setSpacing(true);
        body.setSizeFull();

        Div card = new Div(body);
        card.setWidthFull();
        card.setHeightFull();
        card.getStyle()
                .set("background", "#FFFFFF")
                .set("border", "1px solid #E5E7EB")
                .set("border-radius", "12px")
                .set("padding", "1.5rem")
                .set("box-shadow", "0 8px 24px rgba(15, 23, 42, 0.06)")
                .set("box-sizing", "border-box");
        card.getElement().setAttribute("role", "main");
        return card;
    }

    /** Kartu form untuk halaman login/register (lebar maksimum 420px). */
    static Div authCard(Component... content) {
        VerticalLayout form = new VerticalLayout(content);
        form.setPadding(false);
        form.setSpacing(false);
        form.setWidthFull();
        form.getStyle().set("gap", "0.45rem");

        Div card = new Div(form);
        card.getElement().setAttribute("role", "main");
        card.getStyle()
                .set("width", "100%")
                .set("max-width", "420px")
                .set("background", "#FFFFFF")
                .set("border", "1px solid #E5E7EB")
                .set("border-radius", "12px")
                .set("padding", "1.35rem")
                .set("box-shadow", "0 8px 24px rgba(15, 23, 42, 0.08)")
                .set("box-sizing", "border-box");
        return card;
    }
}