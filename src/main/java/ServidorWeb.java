import java.io.*;
import java.net.*;
import java.util.*;

public final class ServidorWeb {
        public static void main(String argv[]) throws Exception {
                int puertoSalida = 7894;
                ServerSocket socketEscucha = new ServerSocket(puertoSalida);
                while (true) {
                        Socket deConexion = socketEscucha.accept();// alguien deConexion realiza la llamada
                        SolicitudHttp solicitudHttp = new SolicitudHttp(deConexion); // Se atiende la llamada mediante
                                                                                     // deConexion
                        Thread hilo = new Thread(solicitudHttp);
                        hilo.start();
                }
        }
}

final class SolicitudHttp implements Runnable {
        final static String CRLF = "\r\n";
        Socket socket;

        public SolicitudHttp(Socket socket) {
                this.socket = socket;
        }

        public void run() {
                try {
                        procesoSolicitud();
                } catch (Exception e) {
                        System.out.println(e);
                }
        }

        public void procesoSolicitud() throws Exception {

                // Referencia al stream de salida del socket.
                DataOutputStream os = new DataOutputStream(socket.getOutputStream());

                // Referencia y filtros (InputStreamReader y BufferedReader)para el stream de
                // entrada.
                BufferedReader br = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                String lineaSolicitud = br.readLine();
                System.out.println(lineaSolicitud);

                String header;

                while ((header = br.readLine()) != null && !header.isEmpty()) {
                        System.out.println(header);
                }

                StringTokenizer partesLinea = new StringTokenizer(lineaSolicitud);
                partesLinea.nextToken();
                String nombreArchivo = partesLinea.nextToken();
                nombreArchivo = "." + nombreArchivo;

                if (nombreArchivo.equals("./")) {
                        nombreArchivo = "./index.html";
                }

                FileInputStream fis = null;
                boolean existeArchivo = true;
                try {
                        fis = new FileInputStream(nombreArchivo);
                } catch (FileNotFoundException e) {
                        existeArchivo = false;
                }

                String lineaDeEstado = null;
                String lineaDeTipoContenido = null;
                String cuerpoMensaje = null;

                if (existeArchivo) {
                        lineaDeEstado = "HTTP/1.0 200 OK" + CRLF;
                        lineaDeTipoContenido = "Content-type: " + contentType(nombreArchivo) + CRLF;
                } else {
                        lineaDeEstado = "HTTP/1.0 404 Not Found" + CRLF;
                        lineaDeTipoContenido = "Content-type: text/html" + CRLF;
                        cuerpoMensaje = "<HTML>"
                                        + "<HEAD><TITLE>404 Not Found</TITLE></HEAD>"
                                        + "<BODY><b>404</b> Not Found</BODY></HTML>";
                }

                os.writeBytes(lineaDeEstado);
                os.writeBytes(lineaDeTipoContenido);
                os.writeBytes(CRLF);

                if (existeArchivo) {
                        enviarBytes(fis, os);
                        fis.close();
                } else {
                        os.writeBytes(cuerpoMensaje);
                }

                os.close();
                br.close();
                socket.close();
        }
        
        private static void enviarBytes(FileInputStream fis, OutputStream os) throws Exception {
                byte[] buffer = new byte[1024];
                int bytes = 0;

                while ((bytes = fis.read(buffer)) != -1) {
                        os.write(buffer, 0, bytes);
                }
        }

        private static String contentType(String nombreArchivo) {
                if (nombreArchivo.endsWith(".htm") || nombreArchivo.endsWith(".html")) {
                        return "text/html";
                }
                if (nombreArchivo.endsWith(".gif")) {
                        return "image/gif";
                }
                if (nombreArchivo.endsWith(".jpg") || nombreArchivo.endsWith(".jpeg")) {
                        return "image/jpeg";
                }
                return "application/octet-stream";
        }
}
