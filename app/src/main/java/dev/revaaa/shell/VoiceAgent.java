package dev.revaaa.shell;
import java.util.Locale;
import java.util.regex.*;
/** Local, allowlisted natural-language intent parser; no network, camera or arbitrary shell. */
final class VoiceAgent {
    static String command(String input){
        String s=input.trim().toLowerCase(Locale.ROOT).replaceAll("[?!.,]+$","").replaceAll("\\s+"," ");
        s=s.replaceFirst("^(hey revaaa?|hey reva|revaaa?|please)[,.:]?\\s+","").replaceFirst("^please\\s+","");
        if(s.equals("help")||s.equals("what can you do"))return "help";
        if(s.equals("status")||s.equals("battery")||s.equals("system status")||s.contains("battery level")||s.matches("(how much|what is my|what's my) battery.*"))return "status";
        if(s.equals("time")||s.equals("what time is it")||s.equals("tell me the time"))return "time";
        if(s.equals("date")||s.equals("what is the date")||s.equals("what day is it"))return "date";
        if(s.equals("recall")||s.equals("open memories")||s.equals("show my memories"))return "recall";
        if(s.equals("quick")||s.equals("quick settings")||s.equals("open control panel"))return "quick";
        if(s.equals("home")||s.equals("go home"))return "home";
        if(s.equals("apps")||s.equals("show apps")||s.equals("show my apps"))return "apps";
        if(s.equals("stop focus")||s.equals("focus stop")||s.equals("cancel focus timer"))return "focus stop";
        Matcher m=Pattern.compile("^(?:focus|start (?:a )?focus(?: session)?(?: for)?|set (?:a )?timer(?: for)?) (\\d{1,3})(?: minutes?)?$").matcher(s);
        if(m.matches())return "focus "+m.group(1);
        m=Pattern.compile("^(?:mode |switch to |activate )(study|build|founder)(?: mode)?$").matcher(s);
        if(m.matches())return "mode "+m.group(1);
        m=Pattern.compile("^(?:open|launch|start) (.{1,80})$").matcher(s);
        if(m.matches())return "open "+m.group(1);
        m=Pattern.compile("^(?:find|search for) (.{1,80})$").matcher(s);
        if(m.matches())return "find "+m.group(1);
        return "";
    }
}
