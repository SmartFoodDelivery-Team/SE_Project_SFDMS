package com.smartfood.presentation.fx;

import java.util.function.BiConsumer;

import javafx.concurrent.Worker;
import javafx.scene.layout.StackPane;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import netscape.javascript.JSObject;

/** Small interactive OpenStreetMap view with an optional draggable delivery pin. */
public final class LeafletMap extends StackPane {
    private final WebView webView = new WebView();
    private final WebEngine engine = webView.getEngine();
    private BiConsumer<Double, Double> pinListener;
    private boolean ready;
    private double latitude = 31.9038;
    private double longitude = 35.2034;

    public LeafletMap(double height) {
        getStyleClass().add("map-panel");
        setMinHeight(height);
        setPrefHeight(height);
        setMaxHeight(height);
        webView.setContextMenuEnabled(false);
        webView.setMinHeight(height);
        webView.setPrefHeight(height);
        webView.setMaxHeight(height);
        getChildren().add(webView);

        engine.getLoadWorker().stateProperty().addListener((obs, oldState, newState) -> {
            if (newState == Worker.State.SUCCEEDED) {
                ready = true;
                JSObject window = (JSObject) engine.executeScript("window");
                window.setMember("javaBridge", this);
                engine.executeScript("initializeMap(" + latitude + "," + longitude + ")");
            }
        });
        engine.loadContent(html());
    }

    public void setPinListener(BiConsumer<Double, Double> listener) {
        pinListener = listener;
    }

    public void setPin(double lat, double lon) {
        latitude = lat;
        longitude = lon;
        if (ready) {
            engine.executeScript("setPin(" + latitude + "," + longitude + ")");
        }
    }

    public void showRoute(double restaurantLat, double restaurantLon, double driverLat, double driverLon,
                          double destinationLat, double destinationLon, boolean showDriver) {
        latitude = destinationLat;
        longitude = destinationLon;
        if (ready) {
            engine.executeScript("showRoute(" + restaurantLat + "," + restaurantLon + "," + driverLat + ","
                    + driverLon + "," + destinationLat + "," + destinationLon + "," + showDriver + ")");
        }
    }

    /** Called from Leaflet when a customer places or drags the destination pin. */
    public void pinMoved(double lat, double lon) {
        latitude = lat;
        longitude = lon;
        if (pinListener != null) {
            pinListener.accept(lat, lon);
        }
    }

    private static String html() {
        return "<!DOCTYPE html><html><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width, initial-scale=1.0'>"
                + "<link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'>"
                + "<script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>"
                + "<style>html,body,#map{height:100%;width:100%;margin:0;background:#f1f0e8}"
                + ".leaflet-container{font:12px 'Segoe UI',Arial,sans-serif}</style></head><body><div id='map'></div>"
                + "<script>let map,pin,routeLayer,markers=[];"
                + "function initializeMap(lat,lon){map=L.map('map').setView([lat,lon],14);"
                + "L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,"
                + "attribution:'&copy; <a href=\"https://www.openstreetmap.org/copyright\">OpenStreetMap</a> contributors'})"
                + ".addTo(map);setPin(lat,lon);map.on('click',e=>movePin(e.latlng.lat,e.latlng.lng));}"
                + "function movePin(lat,lon){pin.setLatLng([lat,lon]);if(window.javaBridge)"
                + "window.javaBridge.pinMoved(lat,lon);}"
                + "function setPin(lat,lon){if(!map)return;if(routeLayer){map.removeLayer(routeLayer);routeLayer=null;}"
                + "markers.forEach(m=>map.removeLayer(m));markers=[];"
                + "if(!pin){pin=L.marker([lat,lon],{draggable:true}).addTo(map);"
                + "pin.on('dragend',e=>{const p=e.target.getLatLng();"
                + "if(window.javaBridge)window.javaBridge.pinMoved(p.lat,p.lng);});}"
                + "else pin.setLatLng([lat,lon]);map.setView([lat,lon],14);}"
                + "function showRoute(restaurantLat,restaurantLon,driverLat,driverLon,destLat,destLon,showDriver){"
                + "if(pin){map.removeLayer(pin);pin=null;}if(routeLayer)map.removeLayer(routeLayer);"
                + "markers.forEach(m=>map.removeLayer(m));markers=[];"
                + "const start=[restaurantLat,restaurantLon],end=[destLat,destLon];"
                + "routeLayer=L.polyline([start,end],{color:'#536d50',weight:4,dashArray:'7 8'}).addTo(map);"
                + "markers.push(L.circleMarker(start,{radius:8,color:'#3e563e',fillColor:'#536d50',fillOpacity:1})"
                + ".bindTooltip('Restaurant').addTo(map));"
                + "markers.push(L.circleMarker(end,{radius:8,color:'#a64c40',fillColor:'#c36c5d',fillOpacity:1})"
                + ".bindTooltip('Delivery address').addTo(map));"
                + "if(showDriver)markers.push(L.circleMarker([driverLat,driverLon],{radius:7,color:'#9a6b39',"
                + "fillColor:'#c99956',fillOpacity:1}).bindTooltip('Courier last location').addTo(map));"
                + "map.fitBounds(routeLayer.getBounds().pad(0.22));}</script></body></html>";
    }
}
