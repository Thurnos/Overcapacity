package overcapacity;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Data catalog. Override with a content.json beside the JAR, or use bundled defaults. */
public final class Content {
    private static final Map<String,Object> ROOT=load();
    private Content(){}
    public record Entry(Map<String,Object> values){
        public String text(String key){if(values.get(key) instanceof String s)return s;throw new IllegalArgumentException("Missing text: "+key);}
        public int integer(String key){if(values.get(key) instanceof Integer i&&i>0)return i;throw new IllegalArgumentException("Expected positive integer: "+key);}
    }
    @SuppressWarnings("unchecked")
    public static Entry entry(String group,String id){Object g=ROOT.get(group);if(g instanceof Map<?,?> m&&m.get(id) instanceof Map<?,?> e)return new Entry((Map<String,Object>)e);throw new IllegalArgumentException("Missing content: "+group+"/"+id);}
    @SuppressWarnings("unchecked")
    private static Map<String,Object> load(){try{String text;Path override=Path.of("content.json");if(Files.isRegularFile(override))text=Files.readString(override);else try(InputStream in=Content.class.getResourceAsStream("/content.json")){if(in==null)throw new IOException("Bundled content.json missing");text=new String(in.readAllBytes(),StandardCharsets.UTF_8);}Parser p=new Parser(text);Map<String,Object> root=p.object();p.ws();if(p.i!=text.length())throw p.err("Trailing input");return root;}catch(Exception e){throw new IllegalStateException("Unable to load game content",e);}}
    /** Strict small JSON subset: nested objects, strings and positive integer stats. */
    private static final class Parser{
        final String s;int i;Parser(String s){this.s=s;}
        void ws(){while(i<s.length()&&Character.isWhitespace(s.charAt(i)))i++;}
        boolean take(char c){ws();if(i<s.length()&&s.charAt(i)==c){i++;return true;}return false;}
        void expect(char c){if(!take(c))throw err("Expected "+c);}
        IllegalArgumentException err(String m){return new IllegalArgumentException(m+" at offset "+i);}
        Map<String,Object> object(){expect('{');Map<String,Object> m=new LinkedHashMap<>();if(take('}'))return m;do{String key=string();expect(':');ws();Object v;if(i>=s.length())throw err("Missing value");char c=s.charAt(i);if(c=='{')v=object();else if(c=='"')v=string();else{int a=i;while(i<s.length()&&Character.isDigit(s.charAt(i)))i++;if(a==i)throw err("Expected string, object or integer");v=Integer.parseInt(s.substring(a,i));}if(m.putIfAbsent(key,v)!=null)throw err("Duplicate key "+key);}while(take(','));expect('}');return m;}
        String string(){expect('"');StringBuilder b=new StringBuilder();while(i<s.length()){char c=s.charAt(i++);if(c=='"')return b.toString();if(c=='\\'){if(i>=s.length())throw err("Incomplete escape");char e=s.charAt(i++);switch(e){case '"','\\','/'->b.append(e);case 'n'->b.append('\n');case 'r'->b.append('\r');case 't'->b.append('\t');case 'b'->b.append('\b');case 'f'->b.append('\f');case 'u'->{if(i+4>s.length())throw err("Invalid unicode escape");b.append((char)Integer.parseInt(s.substring(i,i+4),16));i+=4;}default->throw err("Unknown escape");}}else{if(c<32)throw err("Control character");b.append(c);}}throw err("Unclosed string");}
    }
}
