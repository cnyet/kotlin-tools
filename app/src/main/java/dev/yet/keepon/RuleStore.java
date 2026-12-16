package dev.yet.keepon;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 简单的规则存储：SharedPreferences + JSON。 */
public class RuleStore {

    public static final int NEVER = -1; // 分钟

    private final SharedPreferences sp;

    public RuleStore(Context c) {
        sp = c.getSharedPreferences("keepon", Context.MODE_PRIVATE);
    }

    public static class Rule {
        public String pkg = "";
        public String label = "";
        public int minutes = 30;
        public boolean enabled = true;

        public Rule() {}

        public Rule(String pkg, String label, int minutes) {
            this.pkg = pkg;
            this.label = label;
            this.minutes = minutes;
        }

        public String minutesText() {
            if (minutes == NEVER) return "永不熄灭";
            if (minutes == 60) return "1 小时";
            return minutes + " 分钟";
        }
    }

    public List<Rule> rules() {
        List<Rule> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(sp.getString("rules", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                Rule r = new Rule();
                r.pkg = o.optString("pkg", "");
                r.label = o.optString("label", r.pkg);
                r.minutes = o.optInt("minutes", 30);
                r.enabled = o.optBoolean("enabled", true);
                if (!r.pkg.isEmpty()) out.add(r);
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    public void save(List<Rule> rules) {
        JSONArray a = new JSONArray();
        try {
            for (Rule r : rules) {
                JSONObject o = new JSONObject();
                o.put("pkg", r.pkg);
                o.put("label", r.label);
                o.put("minutes", r.minutes);
                o.put("enabled", r.enabled);
                a.put(o);
            }
        } catch (Exception ignored) {
        }
        sp.edit().putString("rules", a.toString()).apply();
    }

    public Rule find(String pkg) {
        for (Rule r : rules()) {
            if (r.enabled && r.pkg.equals(pkg)) return r;
        }
        return null;
    }

    public boolean hasAny() {
        return !rules().isEmpty();
    }

    /** 离开规则应用后恢复的熄屏时间（毫秒）。 */
    public int baseTimeout() {
        return sp.getInt("base_timeout", 30000);
    }

    public void setBaseTimeout(int ms) {
        sp.edit().putInt("base_timeout", ms).apply();
    }

    public boolean hasBase() {
        return sp.contains("base_timeout");
    }

    public String last() {
        return sp.getString("last_action", "尚未执行");
    }

    public void setLast(String s) {
        sp.edit().putString("last_action", s).apply();
    }
}
