import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class VovaWebServer {
    private static final File DB = new File("vova_users.txt");
    public static void main(String[] args) throws Exception {
        if (!DB.exists()) Files.writeString(DB.toPath(), "foquzo:1234:1:#8A2BE2\nzoloto:1234:2:#00E676\n");
        HttpServer s = HttpServer.create(new InetSocketAddress(Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"))), 0);
        s.createContext("/", e -> { String q = e.getRequestURI().getQuery(); send(e, page(gp(q,"tab"), gp(q,"user"), gp(q,"uid"), gp(q,"col"), gp(q,"err"))); });
                s.createContext("/download", e -> {
            File zf = new File("VovaLauncher.zip");
            if (!zf.exists()) { e.sendResponseHeaders(404, -1); return; }
            byte[] b = Files.readAllBytes(zf.toPath());
            e.getResponseHeaders().set("Content-Type", "application/zip");
            e.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"VovaLauncher.zip\"");
            e.sendResponseHeaders(200, b.length); e.getResponseBody().write(b); e.getResponseBody().close();
        });
        s.createContext("/cfg", e -> {
            String t = gp(e.getRequestURI().getQuery(), "type");
            String cfg = "# VovaVisuals 1.21.11 Config (" + t + ")\r\ntargetEsp=true\r\ntrails=true\r\njumpCircles=true\r\ntrapTimers=true\r\ncosRoseWings=true\r\nhudScale=1.0\r\n";
            byte[] b = cfg.getBytes(StandardCharsets.UTF_8);
            e.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"vovavisuals_" + (t.isEmpty()?"pvp":t) + ".cfg\"");
            e.sendResponseHeaders(200, b.length); e.getResponseBody().write(b); e.getResponseBody().close();
        });
        s.createContext("/register", e -> {
            String b = new String(e.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String u = dec(gp(b,"username")).trim(), p = dec(gp(b,"password")).trim();
            if (u.isEmpty() || p.isEmpty()) { red(e, "/?tab=profile&err=Fill+fields"); return; }
            List<String> ls = Files.readAllLines(DB.toPath());
            for (String l : ls) if (l.toLowerCase().startsWith(u.toLowerCase() + ":")) { red(e, "/?tab=profile&err=Taken"); return; }
            int id = ls.size() + 1;
            Files.writeString(DB.toPath(), u + ":" + p + ":" + id + ":#8A2BE2\n", StandardOpenOption.APPEND);
            red(e, "/?tab=profile&user=" + enc(u) + "&uid=" + id + "&col=%238A2BE2");
        });
        s.createContext("/login", e -> {
            String b = new String(e.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String u = dec(gp(b,"username")).trim(), p = dec(gp(b,"password")).trim();
            for (String l : Files.readAllLines(DB.toPath())) {
                String[] x = l.split(":");
                if (x.length >= 3 && x[0].equalsIgnoreCase(u) && x[1].equals(p)) { red(e, "/?tab=profile&user=" + enc(x[0]) + "&uid=" + x[2] + "&col=" + enc(x.length>3?x[3]:"#8A2BE2")); return; }
            }
            red(e, "/?tab=profile&err=Wrong+login");
        });
                s.createContext("/zip", e -> {
            String v = gp(e.getRequestURI().getQuery(), "v");
            String fn = "1.21.4".equals(v) ? "VovaVisuals-1.21.4.zip" : "VovaVisuals-1.21.11.zip";
            File f = new File("..\\" + fn);
            if (!f.exists()) { e.sendResponseHeaders(404, -1); return; }
            byte[] b = Files.readAllBytes(f.toPath());
            e.getResponseHeaders().set("Content-Type", "application/zip");
            e.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"" + fn + "\"");
            e.sendResponseHeaders(200, b.length); e.getResponseBody().write(b); e.getResponseBody().close();
        });
        s.createContext("/api/login", e -> { String q = e.getRequestURI().getQuery(); String u = dec(gp(q, "user")).trim(), p = dec(gp(q, "pass")).trim(); for (String l : Files.readAllLines(DB.toPath())) { String[] x = l.split(":"); if (x.length >= 3 && x[0].equalsIgnoreCase(u) && x[1].equals(p)) { send(e, "OK:" + x[0] + ":" + x[2] + ":" + x[3]); return; } } send(e, "ERR:Wrong"); });         s.createContext("/api/sync", e -> {
            String u = dec(gp(e.getRequestURI().getQuery(), "user")).trim();
            for (String l : Files.readAllLines(DB.toPath())) {
                String[] x = l.split(":");
                if (x.length >= 3 && x[0].equalsIgnoreCase(u)) {
                    String th = x.length > 4 ? x[4] : "0";
                    String cos = x.length > 5 ? x[5] : "none";
                    send(e, th + ":" + cos);
                    return;
                }
            }
            send(e, "0:none");
        });
        s.createContext("/setcos", e -> {
            String q = e.getRequestURI().getQuery();
            String u = dec(gp(q, "user")).trim(), uid = gp(q, "uid"), col = dec(gp(q, "col")), th = gp(q, "th"), cos = gp(q, "cos");
            List<String> ls = Files.readAllLines(DB.toPath()), out = new ArrayList<>();
            for (String l : ls) {
                String[] x = l.split(":");
                if (x.length >= 3 && x[0].equalsIgnoreCase(u)) {
                    String curTh = x.length > 4 ? x[4] : "0";
                    String curCos = x.length > 5 ? x[5] : "none";
                    if (!th.isEmpty()) curTh = th;
                    if (!cos.isEmpty()) curCos = cos;
                    out.add(x[0] + ":" + x[1] + ":" + x[2] + ":" + (col.isEmpty() ? (x.length > 3 ? x[3] : "#8A2BE2") : col) + ":" + curTh + ":" + curCos);
                } else out.add(l);
            }
            Files.write(DB.toPath(), out);
            red(e, "/?tab=profile&user=" + enc(u) + "&uid=" + uid + "&col=" + enc(col.isEmpty() ? "#8A2BE2" : col));
        });
                s.createContext("/api/news", e -> {
            File nf = new File("vova_news.txt");
            send(e, nf.exists() ? Files.readString(nf.toPath()) : "Welcome to VovaVisuals 1.21.11!");
        });
        s.createContext("/admin/news", e -> {
            String b = new String(e.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String u = dec(gp(b, "user")), uid = gp(b, "uid"), col = dec(gp(b, "col")), txt = dec(gp(b, "text")).trim();
            if ("Admin".equalsIgnoreCase(u) && !txt.isEmpty()) Files.writeString(new File("vova_news.txt").toPath(), txt);
            red(e, "/?tab=profile&user=" + enc(u) + "&uid=" + uid + "&col=" + enc(col));
        });
        s.createContext("/admin/beta", e -> {
            String q = e.getRequestURI().getQuery();
            String u = dec(gp(q, "user")), uid = gp(q, "uid"), col = dec(gp(q, "col"));
            if ("Admin".equalsIgnoreCase(u)) {
                File libs = new File("build/libs");
                if (libs.exists()) {
                    for (File f : libs.listFiles()) {
                        if (f.getName().endsWith(".jar") && !f.getName().endsWith("-sources.jar")) {
                            Files.copy(f.toPath(), new File("vovavisuals-beta.jar").toPath(), StandardCopyOption.REPLACE_EXISTING);
                            Files.writeString(new File("vova_news.txt").toPath(), "[BETA] Released " + f.getName() + " (" + new java.text.SimpleDateFormat("HH:mm").format(new Date()) + ")");
                            break;
                        }
                    }
                }
            }
            red(e, "/?tab=profile&user=" + enc(u) + "&uid=" + uid + "&col=" + enc(col));
        });
        s.createContext("/beta.jar", e -> {
            File bf = new File("vovavisuals-beta.jar");
            if (!bf.exists()) { e.sendResponseHeaders(404, -1); return; }
            byte[] b = Files.readAllBytes(bf.toPath());
            e.getResponseHeaders().set("Content-Type", "application/java-archive");
            e.sendResponseHeaders(200, b.length); e.getResponseBody().write(b); e.getResponseBody().close();
        });
        s.start();
    }
    static void red(HttpExchange e, String l) throws IOException { e.getResponseHeaders().add("Location", l); e.sendResponseHeaders(302, -1); }
    static void send(HttpExchange e, String h) throws IOException { byte[] b = h.getBytes(StandardCharsets.UTF_8); e.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8"); e.sendResponseHeaders(200, b.length); e.getResponseBody().write(b); e.getResponseBody().close(); }
    static String gp(String q, String k) { if (q==null) return ""; for (String p : q.split("&")) { String[] kv = p.split("=",2); if (kv.length==2 && kv[0].equals(k)) return kv[1]; } return ""; }
    static String dec(String s) { return URLDecoder.decode(s, StandardCharsets.UTF_8); }
    static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }
    static String page(String tab, String user, String uid, String col, String err) {
        boolean log = !user.isEmpty(), prof = "profile".equals(tab);
        String u = dec(user), id = uid.isEmpty()?"1":uid, ac = col.isEmpty()?"#8A2BE2":dec(col);
        String ufmt = String.format("#%04d", Integer.parseInt(id));
        String ap = log ? "&user=" + enc(u) + "&uid=" + id + "&col=" + enc(ac) : "";
        String nav = "<a href='/?tab=home"+ap+"' class='a'>Main</a><a href='/?tab=profile"+ap+"' class='a'>"+(log?u+" ["+ufmt+"]":"Profile / Buy")+"</a><button onclick='cycFx()' class='c' id='fxb'>FX: Snow</button>" + (log ? "<a href='/' class='a r'>Logout</a>" : "");
        String body;
        if (prof && log) {
            String dots = "";
            for (String c : new String[]{"#8A2BE2","#00E676","#FF1744","#00B0FF","#FF8C00","#D500F9","#FFD600","#00E5FF","#FF4081","#76FF03"})
                dots += "<a href='/?tab=profile&user="+enc(u)+"&uid="+id+"&col="+enc(c)+"' class='d' style='background:"+c+";outline:"+(c.equals(ac)?"2px solid #fff":"none")+"'></a>";
            body = "<div class='wrap'><div class='row'><div class='card'><div class='pt'><div class='ava' style='background:"+ac+"'>"+u.substring(0,1).toUpperCase()+"</div><div><span class='uid' style='color:"+ac+"'>UID "+ufmt+"</span><h2>"+u+"</h2><small>Fabric 1.21.11 ? Active</small></div></div>" +
                "<div class='cr'><span>Theme Color:</span><div class='dots'>"+dots+"</div></div>" +
                                "<div class='cr'><span>HUD Theme & Cosmetics (Auto-Sync to Game):</span></div><div class='cfgs'>" +
                "<a href='/setcos?user="+enc(u)+"&uid="+id+"&col="+enc(ac)+"&th=0' class='cfg-b'>Purple</a>" +
                "<a href='/setcos?user="+enc(u)+"&uid="+id+"&col="+enc(ac)+"&th=1' class='cfg-b'>Emerald</a>" +
                "<a href='/setcos?user="+enc(u)+"&uid="+id+"&col="+enc(ac)+"&th=2' class='cfg-b'>Blood</a>" +
                "<a href='/setcos?user="+enc(u)+"&uid="+id+"&th=3' class='cfg-b'>Ocean</a>" +
                "<a href='/setcos?user="+enc(u)+"&uid="+id+"&th=4' class='cfg-b'>Sunset</a>" +
                "<a href='/setcos?user="+enc(u)+"&uid="+id+"&th=5' class='cfg-b'>Lime</a></div>" +
                "<div class='cfgs'>" +
                "<a href='/setcos?user="+enc(u)+"&uid="+id+"&col="+enc(ac)+"&cos=rose' class='cfg-b'>Rose Wings</a>" +
                "<a href='/setcos?user="+enc(u)+"&uid="+id+"&col="+enc(ac)+"&cos=wings' class='cfg-b'>Angel Wings</a>" +
                "<a href='/setcos?user="+enc(u)+"&uid="+id+"&col="+enc(ac)+"&cos=cape' class='cfg-b'>Cape</a>" +
                "<a href='/setcos?user="+enc(u)+"&uid="+id+"&col="+enc(ac)+"&cos=hat' class='cfg-b'>China Hat</a>" +
                "<a href='/setcos?user="+enc(u)+"&uid="+id+"&col="+enc(ac)+"&cos=halo' class='cfg-b'>Halo</a>" +
                "<a href='/setcos?user="+enc(u)+"&uid="+id+"&col="+enc(ac)+"&cos=katana' class='cfg-b'>Katana</a>" +
                "<a href='/setcos?user="+enc(u)+"&uid="+id+"&col="+enc(ac)+"&cos=none' class='cfg-b'>Off</a></div>" +
                "<div class='kv'><div><span>HWID</span><b class='ok'>BOUND</b></div><div><span>License</span><b class='ok'>LIFETIME</b></div><div><span>Build</span><b>v5.1</b></div></div>" +
                "<a href='/download' onclick=\"toast('Downloading VovaLauncher 5.1...')\" class='btn' style='background:"+ac+"'>Download VovaLauncher 5.1 (.bat)</a><div class='cfgs'><a href='/zip?v=1.21.11' onclick=\"toast('Downloading 1.21.11 ZIP...')\" class='cfg-b'>Mod 1.21.11 (.ZIP)</a><a href='/zip?v=1.21.4' onclick=\"toast('Downloading 1.21.4 ZIP...')\" class='cfg-b'>Mod 1.21.4 (.ZIP)</a></div></div>" +
                "<div class='card'><h3>Pro Configs & Servers</h3><p class='sub'>One-click ready configs for 1.21.11:</p>" +
                "<div class='cfgs'><a href='/cfg?type=spooky' onclick=\"toast('SpookyTime config saved!')\" class='cfg-b'>SpookyTime</a><a href='/cfg?type=funtime' onclick=\"toast('FunTime config saved!')\" class='cfg-b'>FunTime</a><a href='/cfg?type=fps' onclick=\"toast('FPS Boost config saved!')\" class='cfg-b'>FPS Boost</a></div>" +
                "<div class='srv-row'><div onclick=\"cp('mc.spookytime.net')\" class='srv'><b>SPOOKYTIME</b><span>mc.spookytime.net</span></div><div onclick=\"cp('play.funtime.su')\" class='srv'><b>FUNTIME</b><span>play.funtime.su</span></div></div>" +
                "<div class='term'>[VovaGuard] Protected session for "+u+"<br>[System] Ready to launch 1.21.11</div>" + ("Admin".equalsIgnoreCase(u) ? "<div style='border:1px solid #FFD600;border-radius:10px;padding:12px;margin-top:12px;background:rgba(255,214,0,0.05)'><b style='color:#FFD600'>[ADMIN] Control Panel</b><div class='cfgs' style='margin-top:8px'><a href='/admin/beta?user="+enc(u)+"&uid="+id+"&col="+enc(ac)+"' class='cfg-b' style='background:#FF8C00;color:#000;font-weight:bold'>Publish Beta (.JAR)</a></div><form method='POST' action='/admin/news' style='margin-top:8px;display:flex;gap:6px'><input type='hidden' name='user' value='"+u+"'><input type='hidden' name='uid' value='"+id+"'><input type='hidden' name='col' value='"+ac+"'><input name='text' placeholder='News for launcher...' style='flex:1;padding:6px' required><button class='cfg-b' style='background:#FFD600;color:#000;font-weight:bold'>Post</button></form></div>" : "") + "</div></div></div>";
        } else if (prof) {
            body = "<div class='wrap'>"+(err.isEmpty()?"":"<div class='err'>"+dec(err)+"</div>") + "<div class='row'>" +
                "<form class='card' method='POST' action='/login'><h3>Sign In</h3><input name='username' placeholder='Username' required><input type='password' name='password' placeholder='Password' required><button class='btn' style='background:#1B2030'>Login</button></form>" +
                "<form class='box card' method='POST' action='/register'><h3>Create Account</h3><input name='username' placeholder='Nickname' required><input type='password' name='password' placeholder='Password' required><button class='btn' style='background:"+ac+"'>Register & Get UID</button></form></div></div>";
        } else {
            body = "<div class='wrap'><div class='hero'><h1>Enjoy the game with <span style='color:"+ac+"'>VovaVisuals</span></h1><p>Next-generation visual client for Minecraft Fabric 1.21.11</p>" +
                "<a href='"+(log?"/?tab=profile"+ap:"/?tab=profile")+"' class='btn hero-b' style='background:"+ac+"'>"+(log?"Open Profile & Download":"Get Client & Claim UID")+"</a></div>" +
                "<div class='sec-t'><span>Our Advantages</span><h2>Everything you get with VovaVisuals</h2></div>" +
                "<div class='row'><div class='card'><h3>Best Support</h3><p>Fast updates for 1.21.11 and instant help with setup and configs.</p></div>" +
                "<div class='card'><h3>Beautiful Visuals</h3><p>Target ESP, 3D Cosmetics, Custom Emotes (V) and smooth ClickGUI.</p></div>" +
                "<div class='card'><h3>High Optimization</h3><p>Stable FPS even on weak PCs with clean custom rendering.</p></div></div>" +
                "<div class='pills'><span>24/7 Support</span><span>Regular Updates</span><span>Flexible Settings</span><span>High FPS</span><span>Weak PC Friendly</span><span>Easy Install</span><span>Clean UI</span></div></div>";
        }
        return "<!DOCTYPE html><html><head><meta charset='UTF-8'><title>VovaVisuals</title><style>" +
            "*{box-sizing:border-box;font-family:Segoe UI,sans-serif;margin:0;padding:0}body{background:#08090D;color:#fff;min-height:100vh}" +
            "canvas{position:fixed;inset:0;pointer-events:none;z-index:1}header{position:sticky;top:0;z-index:5;display:flex;justify-content:space-between;align-items:center;padding:15px 48px;background:rgba(10,12,18,.88);backdrop-filter:blur(10px);border-bottom:1px solid #161A26}" +
            ".br{font-weight:900;font-size:18px;color:#fff;text-decoration:none;display:flex;gap:10px;align-items:center}.br b{background:"+ac+";padding:4px 10px;border-radius:7px}" +
            "nav{display:flex;gap:10px;align-items:center}.a,.c{background:#111520;border:1px solid #1D2233;color:#9BA5C4;padding:8px 14px;border-radius:8px;text-decoration:none;font-size:13px;font-weight:600;cursor:pointer;transition:.2s}" +
            ".a:hover,.c:hover{color:#fff;border-color:"+ac+"}.a.r{color:#FF5E7A}.wrap{position:relative;z-index:2;max-width:1060px;margin:0 auto;padding:40px 20px}" +
            ".hero{text-align:center;padding:55px 10px 45px}.hero h1{font-size:46px;font-weight:800;margin-bottom:12px}.hero p{color:#8690B0;font-size:16px;margin-bottom:26px}.hero-b{max-width:250px;margin:0 auto}" +
            ".sec-t{text-align:center;margin:40px 0 22px}.sec-t span{color:"+ac+";font-size:12px;font-weight:700;text-transform:uppercase;letter-spacing:1px}.sec-t h2{font-size:26px;margin-top:4px}" +
            ".row{display:flex;gap:20px;flex-wrap:wrap;justify-content:center}.card{flex:1;min-width:290px;background:#0D1018;border:1px solid #181D2B;border-radius:14px;padding:24px;transition:.2s}" +
            ".card:hover{border-color:"+ac+"}.card h3{margin-bottom:8px;font-size:18px}.card p{color:#7C85A2;font-size:14px;line-height:1.5}" +
            ".pills{display:flex;gap:10px;flex-wrap:wrap;justify-content:center;margin:24px 0}.pills span{background:#0E121C;border:1px solid #1A2030;padding:8px 14px;border-radius:20px;font-size:12px;color:#A5B0D0}" +
            ".pt{display:flex;gap:14px;align-items:center;margin-bottom:16px}.ava{width:54px;height:54px;border-radius:12px;display:flex;align-items:center;justify-content:center;font-size:24px;font-weight:900}" +
            ".uid{font-family:monospace;font-weight:700;font-size:12px}.cr{display:flex;justify-content:space-between;align-items:center;background:#111522;padding:10px;border-radius:8px;margin-bottom:12px;font-size:12px}" +
            ".dots{display:flex;gap:6px;flex-wrap:wrap}.d{width:14px;height:14px;border-radius:50%;display:inline-block}.kv{display:flex;gap:8px;margin-bottom:14px}.kv div{flex:1;background:#111522;padding:10px;border-radius:8px}.kv span{display:block;font-size:10px;color:#6C7590}.ok{color:#00E676}" +
            ".btn{display:block;width:100%;padding:13px;border:none;border-radius:9px;color:#fff;font-weight:700;font-size:13px;text-align:center;text-decoration:none;cursor:pointer;margin-top:10px}" +
            ".cfgs{display:flex;gap:8px;margin:12px 0}.cfg-b{flex:1;background:#131724;border:1px solid #1F263B;padding:10px 6px;border-radius:8px;color:#fff;text-decoration:none;font-size:11px;font-weight:700;text-align:center}.cfg-b:hover{border-color:"+ac+"}" +
            ".srv-row{display:flex;gap:8px;margin-bottom:12px}.srv{flex:1;background:#111522;border:1px solid #1B2133;padding:10px;border-radius:8px;cursor:pointer}.srv b{display:block;font-size:10px;color:#6C7590}.srv span{font-size:11px;color:#fff;font-weight:700}.srv:hover{border-color:"+ac+"}" +
            "input{width:100%;padding:11px;margin-top:10px;background:#111522;border:1px solid #1E2436;border-radius:8px;color:#fff}.term{background:#07080C;padding:10px;border-radius:8px;font-family:monospace;font-size:11px;color:#00E676}" +
            ".err{max-width:360px;margin:0 auto 16px;background:#33101B;border:1px solid #FF1744;color:#FF8A9E;padding:10px;border-radius:8px;text-align:center}" +
            "#tst{position:fixed;bottom:24px;right:24px;z-index:20;background:#121624;border:1px solid "+ac+";padding:12px 18px;border-radius:9px;font-size:13px;font-weight:700;opacity:0;transform:translateY(15px);transition:.25s;pointer-events:none}#tst.show{opacity:1;transform:translateY(0)}" +
            "footer{position:relative;z-index:2;text-align:center;padding:24px;color:#555E78;font-size:12px;border-top:1px solid #141824;margin-top:40px}</style></head><body>" +
            "<canvas id='cn'></canvas><div id='tst'></div><header><a href='/?tab=home"+ap+"' class='br'><b>V</b>VovaVisuals</a><nav>"+nav+"</nav></header>"+body+
            "<footer>Protected by VovaGuard ? ? 2026 VovaVisuals. All rights reserved.</footer>" +
            "<script>let fx=0,c=cn,x=c.getContext('2d'),w,h,f=[];function rs(){w=c.width=innerWidth;h=c.height=innerHeight}onresize=rs;rs();" +
            "for(let i=0;i<130;i++){let z=Math.random();f.push({x:Math.random()*w,y:Math.random()*h,r:z*2.6+.6,s:z*1.5+.4,a:z*.55+.15,w:Math.random()*6.28,ws:.01+Math.random()*.02,ch:Math.random()>.5?'1':'0'});}" +
            "function lp(){x.clearRect(0,0,w,h);if(fx<2){f.forEach(p=>{p.y+=p.s*(fx===1?2.2:1);p.w+=p.ws;if(fx===0)p.x+=Math.sin(p.w)*.55;if(p.y>h){p.y=-5;p.x=Math.random()*w}if(fx===0){x.fillStyle='rgba(215,225,255,'+p.a+')';x.beginPath();x.arc(p.x,p.y,p.r,0,6.28);x.fill()}else{x.fillStyle='rgba(138,43,226,'+(p.a+.15)+')';x.font='12px monospace';x.fillText(p.ch,p.x,p.y)}})}requestAnimationFrame(lp)}lp();" +
            "function cycFx(){fx=(fx+1)%3;fxb.innerText='FX: '+['Snow','Matrix','OFF'][fx];toast('FX: '+['Snow','Matrix','OFF'][fx]);}" +
            "function toast(m){tst.innerText=m;tst.classList.add('show');setTimeout(()=>tst.classList.remove('show'),2400);}function cp(ip){navigator.clipboard.writeText(ip);toast('IP Copied: '+ip);}</script></body></html>";
    }
}
