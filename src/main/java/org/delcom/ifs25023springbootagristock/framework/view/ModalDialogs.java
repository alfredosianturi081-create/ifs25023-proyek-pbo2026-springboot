package org.delcom.ifs25023springbootagristock.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.progressbar.ProgressBar;

/**
 * Pembangun dialog modal seragam: header berwarna primer (#2563EB) atau merah (bahaya),
 * footer abu-abu terang (#F3F4F6) dengan seluruh tombol aksi di sisi kanan.
 */
final class ModalDialogs {

    private static final String PROP_BACKGROUND = "background";
    private static final String PROP_PADDING = "padding";
    private static final String PROP_BOX_SIZING = "box-sizing";
    private static final String PROP_WIDTH = "width";
    private static final String BORDER_BOX = "border-box";
    private static final String WHITE = "#FFFFFF";

    enum Tone {
        PRIMARY("#2563EB"),
        DANGER("#DC2626");

        private final String headerColor;

        Tone(String headerColor) {
            this.headerColor = headerColor;
        }
    }

    private ModalDialogs() {
    }

    static void build(Dialog dialog, String title, Tone tone, ProgressBar loadingBar,
                      Component bodyContent, Button... footerButtons) {
        dialog.setWidth("520px");
        dialog.setMaxWidth("95vw");
        dialog.setResizable(false);
        dialog.addClassName("agristock-dialog");

        Span headerTitle = new Span(title);
        headerTitle.getStyle()
                .set("margin", "0")
                .set("color", WHITE)
                .set("font-size", "1.125rem")
                .set("font-weight", "600")
                .set("line-height", "1.4");

        Div header = new Div(headerTitle);
        header.getStyle()
                .set(PROP_BACKGROUND, tone.headerColor)
                .set(PROP_PADDING, "1rem 1.5rem")
                .set(PROP_BOX_SIZING, BORDER_BOX)
                .set(PROP_WIDTH, "100%");

        loadingBar.setIndeterminate(true);
        loadingBar.setVisible(false);
        loadingBar.getStyle().set("margin", "0").set("height", "4px");

        Div body = new Div(bodyContent);
        body.getStyle()
                .set(PROP_BACKGROUND, WHITE)
                .set(PROP_PADDING, "1.25rem 1.5rem")
                .set("overflow", "auto")
                .set("max-height", "65vh")
                .set(PROP_BOX_SIZING, BORDER_BOX)
                .set(PROP_WIDTH, "100%");

        Div footer = new Div();
        footer.getStyle()
                .set("display", "flex")
                .set("justify-content", "flex-end")
                .set("align-items", "center")
                .set("gap", "0.75rem")
                .set(PROP_BACKGROUND, "#F3F4F6")
                .set("border-top", "1px solid #E5E7EB")
                .set(PROP_PADDING, "0.85rem 1.5rem 1.1rem")
                .set(PROP_BOX_SIZING, BORDER_BOX)
                .set(PROP_WIDTH, "100%");
        for (Button button : footerButtons) {
            button.getStyle().set("cursor", "pointer");
        }
        footer.add(footerButtons);

        Div shell = new Div(header, loadingBar, body, footer);
        shell.getStyle()
                .set("display", "flex")
                .set("flex-direction", "column")
                .set(PROP_WIDTH, "100%")
                .set("overflow", "hidden")
                .set("border-radius", "12px")
                .set(PROP_BACKGROUND, WHITE);

        dialog.removeAll();
        dialog.add(shell);
        dialog.addOpenedChangeListener(event -> {
            if (event.isOpened()) {
                dialog.getElement().executeJs("""
                        const overlay = this.$.overlay;
                        if (!overlay || !overlay.shadowRoot) {
                          return;
                        }
                        const content = overlay.shadowRoot.querySelector('[part="content"]');
                        if (content) {
                          content.style.padding = '0';
                          content.style.overflow = 'visible';
                          content.style.maxHeight = 'none';
                        }
                        const overlayPart = overlay.shadowRoot.querySelector('[part="overlay"]');
                        if (overlayPart) {
                          overlayPart.style.padding = '0';
                          overlayPart.style.overflow = 'hidden';
                        }
                        """);
            }
        });
    }
}