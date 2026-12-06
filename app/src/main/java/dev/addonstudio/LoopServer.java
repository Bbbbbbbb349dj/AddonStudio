package dev.addonstudio;
import java.io.*;import java.net.*;import java.nio.charset.StandardCharsets;import java.util.concurrent.*;
/** Small bounded HTTP/1.1 loopback-only server. No write or configuration endpoints. */
public final class LoopServer implements AutoCloseable {
 public record Response(int code,String body){}
 public interface Handler{Response handle(String path);}
 private final Handler handler;private final int port;private ServerSocket socket;private Thread acceptor;
 private final ThreadPoolExecutor workers=new ThreadPoolExecutor(4,4,0,TimeUnit.SECONDS,new ArrayBlockingQueue<>(16));
 public LoopServer(int port,Handler handler){this.port=port;this.handler=handler;}
 public synchronized void start()throws IOException{if(socket!=null)throw new IllegalStateException("already started");socket=new ServerSocket();socket.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"),port));acceptor=new Thread(()->{while(!socket.isClosed()){try{Socket s=socket.accept();try{workers.execute(()->serve(s));}catch(RejectedExecutionException e){s.close();}}catch(IOException e){break;}}},"addon-http");acceptor.start();}
 public int port(){return socket.getLocalPort();}
 private static String line(InputStream in)throws IOException{ByteArrayOutputStream b=new ByteArrayOutputStream();for(int i=0;i<8192;i++){int c=in.read();if(c==-1||c=='\n')return b.toString("US-ASCII").replace("\r","");b.write(c);}throw new IOException("oversized line");}
 private void serve(Socket s){try(Socket client=s){client.setSoTimeout(3000);InputStream in=client.getInputStream();String first=line(in);String[] p=first.split(" ");if(p.length!=3)return;for(int i=0;i<64;i++){if(line(in).isEmpty())break;if(i==63)return;}Response r;if(p[0].equals("OPTIONS"))r=new Response(204,"");else if(!p[0].equals("GET"))r=new Response(405,"{\"error\":\"method not allowed\"}");else if(!p[1].startsWith("/")||p[1].startsWith("//"))r=new Response(400,"{}");else{try{r=handler.handle(p[1].split("\\?",2)[0]);}catch(Exception e){r=new Response(500,"{\"error\":\"request failed\"}");}}byte[] b=r.body().getBytes(StandardCharsets.UTF_8);String status=switch(r.code()){case 200->"OK";case 204->"No Content";case 400->"Bad Request";case 404->"Not Found";case 405->"Method Not Allowed";default->"Internal Server Error";};OutputStream out=client.getOutputStream();out.write(("HTTP/1.1 "+r.code()+" "+status+"\r\nContent-Type: application/json; charset=utf-8\r\nAccess-Control-Allow-Origin: *\r\nAccess-Control-Allow-Methods: GET, OPTIONS\r\nAccess-Control-Allow-Headers: Content-Type\r\nCache-Control: no-store\r\nConnection: close\r\nContent-Length: "+b.length+"\r\n\r\n").getBytes(StandardCharsets.US_ASCII));out.write(b);out.flush();}catch(IOException ignored){}}
 @Override public synchronized void close(){try{if(socket!=null)socket.close();}catch(IOException ignored){}workers.shutdownNow();}
}
