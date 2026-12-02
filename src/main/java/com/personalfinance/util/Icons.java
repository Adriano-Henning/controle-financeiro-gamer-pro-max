package com.personalfinance.util;

import javafx.scene.Group;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;

/**
 * Ícones vetoriais da interface, desenhados como caminhos SVG em uma grade de 24x24.
 *
 * <p>Os ícones são traços (sem preenchimento); a cor e a espessura vêm do CSS pela classe
 * {@code .icon}, então eles acompanham o estado do elemento (hover, ativo, cor de receita/despesa).</p>
 */
public final class Icons {

    public static final String DASHBOARD = "M4 4h6v7H4z M14 4h6v4h-6z M14 12h6v8h-6z M4 15h6v5H4z";
    public static final String INCOME = "M4 17l6 -6l4 4l6 -7 M15 8h5v5";
    public static final String EXPENSE = "M4 7l6 6l4 -4l6 7 M15 16h5v-5";
    public static final String HISTORY = "M9 6h11 M9 12h11 M9 18h11 M4.5 6h0.01 M4.5 12h0.01 M4.5 18h0.01";
    public static final String REPORTS = "M12 3v9h9 M21 12a9 9 0 1 1 -9 -9";
    public static final String PLUS = "M12 5v14 M5 12h14";
    public static final String EDIT = "M4 20h4l10.5 -10.5a2.1 2.1 0 0 0 -3 -3L5 17v3z M13.5 7.5l3 3";
    public static final String DELETE = "M4 7h16 M10 11v6 M14 11v6 M6 7l1 12a2 2 0 0 0 2 2h6a2 2 0 0 0 2 -2l1 -12 M9 7V4h6v3";
    public static final String CLOSE = "M6 6l12 12 M18 6L6 18";
    public static final String CHECK = "M5 12.5l4.5 4.5L19 7.5";
    public static final String ALERT = "M12 8v5 M12 16.5h0.01 M12 3l9.5 17h-19z";

    /** Tamanho da grade em que os caminhos acima foram desenhados. */
    private static final double BASE_SIZE = 24;

    private Icons() {
    }

    /**
     * Cria um ícone com o tamanho desejado em pixels.
     *
     * <p>O SVG é escalado a partir da grade de 24px. A escala é aplicada em um Group interno e
     * esse Group é envolvido em outro: o Group externo passa a ter os limites já escalados, o que
     * faz o layout reservar o tamanho real do ícone. O StackPane com tamanho fixo centraliza o
     * desenho e evita que ícones com traços diferentes desalinhem textos e botões.</p>
     */
    public static StackPane create(String path, double size) {
        SVGPath svg = new SVGPath();
        svg.setContent(path);
        svg.getStyleClass().add("icon");

        double scale = size / BASE_SIZE;
        Group group = new Group(svg);
        group.setScaleX(scale);
        group.setScaleY(scale);

        StackPane container = new StackPane(new Group(group));
        container.setMinSize(size, size);
        container.setPrefSize(size, size);
        container.setMaxSize(size, size);
        return container;
    }
}
