package org.delcom.ifs25023springbootagristock.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25023springbootagristock.adapter.presenter.AgriPresenter;
import org.delcom.ifs25023springbootagristock.domain.entity.MovementTypeFilter;
import org.delcom.ifs25023springbootagristock.domain.entity.SortOption;
import org.delcom.ifs25023springbootagristock.domain.entity.User;
import org.delcom.ifs25023springbootagristock.domain.exception.DomainException;
import org.delcom.ifs25023springbootagristock.domain.repository.IUserRepository;
import org.delcom.ifs25023springbootagristock.framework.auth.AuthSession;
import org.delcom.ifs25023springbootagristock.usecase.AgriStockUseCase;
import org.delcom.ifs25023springbootagristock.usecase.UserUseCase;

import java.util.Comparator;
import java.util.List;

/** Riwayat pergerakan stok pengguna lain, hanya baca (khusus ADMIN). */
@Route(value = "user-movements", layout = MainLayout.class)
@PageTitle("Pergerakan Pengguna | AgriStock")
public class UserMovementsView extends VerticalLayout implements HasUrlParameter<Integer> {

    private final transient AgriStockUseCase stockUseCase;
    private final transient UserUseCase userUseCase;
    private final transient AgriPresenter presenter;
    private final transient IUserRepository userRepository;

    private final Grid<AgriStockUseCase.MovementEntry> grid = new Grid<>();
    private final H1 title = new H1("Pergerakan Stok Pengguna");
    private final Paragraph subtitle = new Paragraph();

    public UserMovementsView(AgriStockUseCase stockUseCase, UserUseCase userUseCase,
                             AgriPresenter presenter, IUserRepository userRepository) {
        this.stockUseCase = stockUseCase;
        this.userUseCase = userUseCase;
        this.presenter = presenter;
        this.userRepository = userRepository;

        setSizeFull();
        setPadding(true);
        setSpacing(false);
        getStyle().set("background", "#F3F4F6");

        grid.addColumn(e -> e.movement().getId()).setHeader("ID").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(AgriStockUseCase.MovementEntry::inputName).setHeader("Item").setFlexGrow(1);
        grid.addColumn(e -> e.movement().getType().getLabel()).setHeader("Tipe").setAutoWidth(true);
        grid.addColumn(e -> presenter.formatQuantity(e.movement().getQuantity(), e.unit()))
                .setHeader("Jumlah").setAutoWidth(true)
                .setComparator(Comparator.comparingInt(e -> e.movement().getQuantity()));
        grid.addColumn(e -> e.movement().getNote() == null ? "-" : e.movement().getNote())
                .setHeader("Catatan").setFlexGrow(1);
        grid.addComponentColumn(e -> {
            String proof = e.movement().getProofPath();
            if (proof == null || proof.isBlank()) {
                return new Span("-");
            }
            return ImagePreviewDialog.clickableThumbnail("/uploads/" + proof,
                    "Bukti pergerakan #" + e.movement().getId(), "40px");
        }).setHeader("Bukti").setAutoWidth(true).setFlexGrow(0).setSortable(false);
        grid.addColumn(e -> presenter.formatDateTime(e.movement().getCreatedAt()))
                .setHeader("Waktu").setAutoWidth(true)
                .setComparator(Comparator.comparing(e -> e.movement().getCreatedAt()));
        grid.setSizeFull();
        GridStyles.apply(grid);

        title.getStyle().set("margin", "0");
        subtitle.getStyle().set("margin", "0").set("color", "#4B5563");

        Button back = new Button("Kembali", VaadinIcon.ARROW_LEFT.create(),
                event -> UI.getCurrent().navigate(UsersView.class));
        back.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        back.getStyle().set("cursor", "pointer");

        Div card = PageCard.wrap(new HorizontalLayout(back), title, subtitle, grid);
        add(card);
        expand(card);
    }

    @Override
    public void setParameter(BeforeEvent event, Integer userId) {
        User current = AuthSession.currentUser(userRepository).orElse(null);
        if (current == null || !current.isAdmin()) {
            event.forwardTo(AgriStockView.class);
            return;
        }
        try {
            User target = userUseCase.getUser(userId);
            List<AgriStockUseCase.MovementEntry> items = stockUseCase.listMovementsForAdmin(current,
                    target.getId(), null, MovementTypeFilter.ALL, SortOption.NEWEST_FIRST);
            title.setText("Pergerakan Stok " + presenter.formatUserName(target));
            subtitle.setText("Hanya baca  \u2022  " + items.size() + " pergerakan");
            grid.setItems(items);
        } catch (DomainException ignored) {
            event.forwardTo(UsersView.class);
        }
    }
}
