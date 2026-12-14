package cl.sportcenter.model;
public enum EstadoReserva { SOLICITADA("Solicitada"),CONFIRMADA("Confirmada"),ANULADA("Anulada"),REALIZADA("Realizada"); private final String label;EstadoReserva(String s){label=s;}public String getEtiqueta(){return label;}@Override public String toString(){return label;} }
