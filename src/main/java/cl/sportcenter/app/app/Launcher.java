package cl.sportcenter.app.app;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
public class Launcher extends Application {
    @Override public void start(Stage stage)throws Exception{FXMLLoader f=new FXMLLoader(getClass().getResource("/fxml/main-view.fxml"));Scene s=new Scene(f.load(),1100,720);s.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());stage.setTitle("SportCenter Pro Players");stage.setMinWidth(900);stage.setMinHeight(620);stage.setScene(s);stage.show();}
    public static void main(String[]args){launch(args);}
}
