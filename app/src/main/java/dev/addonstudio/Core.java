package dev.addonstudio;

import java.net.*;
import java.util.*;
import java.util.regex.*;
import java.nio.charset.StandardCharsets;

/** Pure JVM logic shared by the app and offline tests. */
public final class Core {
    public static final String DIRECTORY="https://raw.githubusercontent.com/fmhy/edit/refs/heads/main/docs/video.md";
    public static final String MANIFEST="http://127.0.0.1:7000/manifest.json";
    public record Entry(String name,String url,String category) {}
    public record Request(String type,String id) {}
    private static final Pattern LINK=Pattern.compile("\\[([^\\]\\n]+)\\]\\((https://[^\\s)]+)\\)");
    private static final Pattern ID=Pattern.compile("tt[0-9]{5,12}(?::[0-9]{1,4}:[0-9]{1,5})?");
    public static List<Entry> directory(String markdown){
        Map<String,Entry> found=new LinkedHashMap<>(); String category="Uncategorized"; boolean fence=false;
        for(String raw:markdown.split("\\R")){
            String line=raw.trim(); if(line.startsWith("```")){fence=!fence;continue;} if(fence)continue;
            if(line.matches("#{1,6}\\s+.*")){category=line.replaceFirst("^#+\\s+","").replaceAll("\\s*\\{#[^}]+}\\s*$", "");continue;}
            if(!line.matches("(?:[-*+]\\s+|[0-9]+\\.\\s+).*"))continue;
            Matcher m=LINK.matcher(line); while(m.find()){
                String url=m.group(2); if(!https(url))continue;
                URI u=URI.create(url); String host=u.getHost().toLowerCase(Locale.ROOT);
                if(host.equals("fmhy.net")||host.endsWith(".fmhy.net")||host.equals("github.com")||host.equals("discord.gg")||host.equals("reddit.com")||host.endsWith(".reddit.com"))continue;
                String key=host+(u.getPath()==null?"":u.getPath().replaceAll("/+$",""))+(u.getRawQuery()==null?"":"?"+u.getRawQuery());
                found.putIfAbsent(key,new Entry(m.group(1).replace("*", ""),url,category));
                if(found.size()>=2000)return new ArrayList<>(found.values());
            }
        } return new ArrayList<>(found.values());
    }
    public static boolean https(String s){try{URI u=URI.create(s);return "https".equalsIgnoreCase(u.getScheme())&&u.getHost()!=null&&u.getUserInfo()==null&&u.getFragment()==null;}catch(Exception e){return false;}}
    public static boolean publicAddress(InetAddress a){byte[] b=a.getAddress();return !(a.isAnyLocalAddress()||a.isLoopbackAddress()||a.isLinkLocalAddress()||a.isSiteLocalAddress()||a.isMulticastAddress()||(b.length==16&&(b[0]&0xfe)==0xfc)||(b.length==4&&((b[0]&255)==0||(b[0]&255)==100&&(b[1]&192)==64||(b[0]&255)>=224||(b[0]&255)==198&&((b[1]&255)==18||(b[1]&255)==19))));}
    public static Request route(String path){Matcher m=Pattern.compile("^/stream/(movie|series)/([^/]+)\\.json$").matcher(path);if(!m.matches())return null;try{String id=URLDecoder.decode(m.group(2),StandardCharsets.UTF_8.name());if(!validId(m.group(1),id))return null;return new Request(m.group(1),id);}catch(Exception e){return null;}}
    public static boolean validId(String type,String id){return ID.matcher(id).matches()&&((type.equals("movie")&&!id.contains(":"))||(type.equals("series")&&id.contains(":")));}
    public static boolean media(String url){if(!https(url))return false;String path=URI.create(url).getPath().toLowerCase(Locale.ROOT);return path.matches(".*\\.(mp4|m4v|webm|mkv|m3u8|mpd|mov|ts)$");}
    public static String expand(String template,Request r){return template.replace("{id}",r.id()).replace("{type}",r.type());}
    public static boolean exactId(String text,String id){return Pattern.compile("(?<![A-Za-z0-9:])"+Pattern.quote(id)+"(?![A-Za-z0-9:])").matcher(text).find();}
    public static int quality(String text){Matcher m=Pattern.compile("(?i)(2160|1080|720|480|360)p?").matcher(text);return m.find()?Integer.parseInt(m.group(1)):text.toLowerCase(Locale.ROOT).contains("4k")?2160:0;}
}
