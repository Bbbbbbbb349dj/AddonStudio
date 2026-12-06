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
    private static final Pattern ID=Pattern.compile("tt[0-9]{5,12}(?::[0-9]{1,4}:[0-9]{1,5})?");
    // Avoid platform-specific regex semantics in the Android directory importer.
    public static List<Entry> directory(String markdown){
        Map<String,Entry> found=new LinkedHashMap<>();
        String category="Uncategorized";
        boolean fence=false;
        if(markdown==null||markdown.isEmpty())return new ArrayList<>();
        for(int start=0;start<markdown.length();){
            int end=markdown.indexOf('\n',start);
            if(end<0)end=markdown.length();
            int length=end-start;
            if(length>16384){start=end+1;continue;}
            String line=markdown.substring(start,end).trim();start=end+1;
            if(line.startsWith("```")||line.startsWith("~~~")){fence=!fence;continue;}
            if(fence||line.isEmpty())continue;
            int h=0;while(h<line.length()&&line.charAt(h)=='#')h++;
            if(h>=1&&h<=6&&h<line.length()&&Character.isWhitespace(line.charAt(h))){
                category=line.substring(h).trim();
                int anchor=category.lastIndexOf("{#");
                if(anchor>=0&&category.endsWith("}"))category=category.substring(0,anchor).trim();
                if(category.isEmpty())category="Uncategorized";
                continue;
            }
            int bullet=0;
            char first=line.charAt(0);
            if((first=='-'||first=='*'||first=='+')&&line.length()>1&&Character.isWhitespace(line.charAt(1)))bullet=2;
            else{
                while(bullet<line.length()&&line.charAt(bullet)>='0'&&line.charAt(bullet)<='9')bullet++;
                if(bullet==0||bullet+1>=line.length()||line.charAt(bullet)!='.'||!Character.isWhitespace(line.charAt(bullet+1)))continue;
                bullet+=2;
            }
            for(int pos=bullet;pos<line.length();){
                int open=line.indexOf('[',pos);if(open<0)break;
                int close=line.indexOf(']',open+1);if(close<0)break;
                if(close+1>=line.length()||line.charAt(close+1)!='('){pos=open+1;continue;}
                int u=close+2, v=u, depth=0;
                boolean angled=u<line.length()&&line.charAt(u)=='<';
                if(angled){u++;v=line.indexOf('>',u);if(v<0){pos=close+2;continue;}}
                else{
                    while(v<line.length()){
                        char ch=line.charAt(v);
                        if(Character.isWhitespace(ch))break;
                        if(ch=='(')depth++;
                        else if(ch==')'){if(depth==0)break;depth--;}
                        v++;
                    }
                }
                pos=Math.max(v+1,close+2);
                if(v<=u||v-u>4096)continue;
                if(!angled&&(v>=line.length()||line.charAt(v)!=')'))continue;
                String url=line.substring(u,v);
                String name=line.substring(open+1,close).replace("*","").trim();
                if(name.isEmpty()||!https(url))continue;
                try{
                    URI uri=URI.create(url);String host=uri.getHost().toLowerCase(Locale.ROOT);
                    if(host.equals("fmhy.net")||host.endsWith(".fmhy.net")||host.equals("github.com")||host.equals("discord.gg")||host.equals("reddit.com")||host.endsWith(".reddit.com"))continue;
                    String path=uri.getPath()==null?"":uri.getPath();
                    while(path.endsWith("/"))path=path.substring(0,path.length()-1);
                    String key=host+path+(uri.getRawQuery()==null?"":"?"+uri.getRawQuery());
                    found.putIfAbsent(key,new Entry(name,url,category));
                    if(found.size()>=2000)return new ArrayList<>(found.values());
                }catch(RuntimeException ignored){/* Skip a malformed entry, not the entire directory. */}
            }
        }
        return new ArrayList<>(found.values());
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
