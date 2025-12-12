module boch.demo1 {
    requires javafx.controls;
    requires javafx.fxml;
    requires org.apache.poi.poi;
    requires org.apache.poi.ooxml;

    opens boch.demo1 to javafx.fxml;
    exports boch.demo1;
}