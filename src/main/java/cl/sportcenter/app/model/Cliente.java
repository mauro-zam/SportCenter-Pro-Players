package cl.sportcenter.model;
public class Cliente {
    private final String rut;private final String nombre,telefono,correo;
    public Cliente(String rut,String nombre,String telefono,String correo){if(rut==null||rut.isBlank())throw new IllegalArgumentException("El RUT es obligatorio.");if(nombre==null||nombre.isBlank())throw new IllegalArgumentException("El nombre es obligatorio.");if(telefono==null||!telefono.matches("\\d{9}"))throw new IllegalArgumentException("El teléfono debe contener 9 dígitos.");if(correo==null||!correo.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))throw new IllegalArgumentException("El correo no es válido.");this.rut=rut.trim().toUpperCase();this.nombre=nombre.trim();this.telefono=telefono;this.correo=correo.trim();}
    public String getRut(){return rut;}public String getNombre(){return nombre;}public String getTelefono(){return telefono;}public String getCorreo(){return correo;}@Override public String toString(){return nombre+" ("+rut+")";}
}
