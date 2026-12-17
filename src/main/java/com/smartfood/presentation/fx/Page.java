package com.smartfood.presentation.fx;

import javafx.scene.Node;

/** A screen that can be hosted by the application shell. */
public interface Page {
    /** The node to display. Built once and reused. */
    Node getView();

    /** Called every time the page is shown so it can reload data from the services. */
    void refresh();
}
