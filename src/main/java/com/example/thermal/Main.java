package com.example.thermal;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application {

    private static boolean opencvLoaded = false;
    private static User currentUser     = null;

    static {
        loadOpenCV();
    }

    private static void loadOpenCV() {
        // Try platform-specific paths first, then fallback to System.loadLibrary
        java.util.List<String> paths = new java.util.ArrayList<>();
        // Windows: support both bundled 4.12 DLL and older 4.7 DLL.
        paths.add("lib/opencv_java4120.dll");
        paths.add("lib/opencv_java470.dll");
        paths.add("C:/opencv/build/java/x64/opencv_java4120.dll");
        paths.add("C:/opencv/build/java/x64/opencv_java470.dll");
        // Linux paths.
        paths.add("/usr/lib/jni/libopencv_java4120.so");
        paths.add("/usr/lib/jni/libopencv_java470.so");
        paths.add("/usr/lib/x86_64-linux-gnu/jni/libopencv_java4120.so");
        paths.add("/usr/lib/x86_64-linux-gnu/jni/libopencv_java470.so");
        paths.add("lib/libopencv_java4120.so");
        paths.add("lib/libopencv_java470.so");

        // Also load any OpenCV native library present in lib/.
        java.io.File libDir = new java.io.File("lib");
        java.io.File[] nativeLibs = libDir.listFiles((dir, name) ->
                name.startsWith("opencv_java") && (name.endsWith(".dll") || name.endsWith(".so")));
        if (nativeLibs != null) {
            for (java.io.File f : nativeLibs) paths.add(f.getPath());
        }

        for (String path : paths) {
            try {
                java.io.File nativeFile = new java.io.File(path);
                if (!nativeFile.exists()) continue;
                System.load(nativeFile.getAbsolutePath());
                opencvLoaded = true;
                System.out.println("[OpenCV] Loaded from: " + path);
                return;
            } catch (UnsatisfiedLinkError ignored) {}
        }

        // Last resort: rely on java.library.path
        try {
            System.loadLibrary(org.opencv.core.Core.NATIVE_LIBRARY_NAME);
            opencvLoaded = true;
            System.out.println("[OpenCV] Loaded via java.library.path");
        } catch (UnsatisfiedLinkError e) {
            System.err.println("[OpenCV] NOT loaded – running in mock mode. " + e.getMessage());
        }
    }

    public static boolean isOpenCVLoaded() { return opencvLoaded; }

    public static User getCurrentUser()          { return currentUser; }
    public static void setCurrentUser(User user) { currentUser = user; }

    @Override
    public void start(Stage primaryStage) throws Exception {
        showLogin(primaryStage);
    }

    public static void showLogin(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(Main.class.getResource("login.fxml"));
        Parent root = loader.load();
        Scene scene = new Scene(root, 480, 560);
        scene.getStylesheets().add(Main.class.getResource("dashboard.css").toExternalForm());
        stage.setTitle("Thermal Detection System – Login");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();
    }

    public static void showDashboard(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(Main.class.getResource("dashboard.fxml"));
        Parent root = loader.load();
        Scene scene = new Scene(root, 1280, 820);
        scene.getStylesheets().add(Main.class.getResource("dashboard.css").toExternalForm());
        stage.setTitle("Thermal Panel Monitoring – " + currentUser.getUsername());
        stage.setScene(scene);
        stage.setResizable(true);
        stage.show();
    }

    public static void showAdmin(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(Main.class.getResource("admin.fxml"));
        Parent root = loader.load();
        Scene scene = new Scene(root, 1100, 700);
        scene.getStylesheets().add(Main.class.getResource("dashboard.css").toExternalForm());
        stage.setTitle("Admin Panel – Thermal Detection System");
        stage.setScene(scene);
        stage.show();
    }

    @Override
    public void stop() {
        DatabaseManager.closeConnection();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
