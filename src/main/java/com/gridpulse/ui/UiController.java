package com.gridpulse.ui;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.bind.annotation.*;

@Controller
public class UiController {
    private final GridPulseClient client;
    public UiController(GridPulseClient client) { this.client = client; }

    @GetMapping("/")
    public String home(Model model, HttpSession session) { addSession(model,session); return "home"; }

    @GetMapping("/login") public String loginPage() { return "login"; }

    @PostMapping("/login")
    public String login(@RequestParam String username, @RequestParam String password, Model model, HttpSession session) {
        try {
            var r=client.login(username,password);
            session.setAttribute("token",r.get("token"));
            session.setAttribute("username",r.get("username"));
            return "redirect:/";
        } catch(Exception e) {
            model.addAttribute("error","Login failed. Check username and password.");
            return "login";
        }
    }

    @GetMapping("/register") public String registerPage(){ return "register"; }

    @PostMapping("/register")
    public String register(@RequestParam String username,@RequestParam String password,Model model){
        try { client.register(username,password); model.addAttribute("message","Registration successful. Please login."); }
        catch(Exception e){ model.addAttribute("error","Registration failed. Username may already exist."); }
        return "register";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session){ session.invalidate(); return "redirect:/"; }

    @GetMapping("/meters")
    public String meters(Model model,HttpSession session){
        String token=token(session); if(token==null)return "redirect:/login";
        try{ model.addAttribute("meters",client.meters(token)); addSession(model,session); return "meters"; }
        catch(Exception e){return error(model,e,session);}
    }

    @PostMapping("/meters")
    public String createMeter(@RequestParam String meterNumber,@RequestParam String location,@RequestParam double threshold,
                              Model model,HttpSession session){
        String token=token(session); if(token==null)return "redirect:/login";
        try{client.createMeter(token,meterNumber,location,threshold); return "redirect:/meters";}
        catch(Exception e){return error(model,e,session);}
    }

    @GetMapping("/usage")
    public String usage(Model model,HttpSession session){
        String token=token(session); if(token==null)return "redirect:/login";
        try{model.addAttribute("usage",client.usage(token)); addSession(model,session); return "usage";}
        catch(Exception e){return error(model,e,session);}
    }

    @PostMapping("/usage")
    public String createUsage(@RequestParam long meterId,@RequestParam double consumptionKwh,
                              @RequestParam double voltage,@RequestParam double current,
                              @RequestParam(required=false) Double threshold,
                              HttpSession session,Model model){
        String token=token(session); if(token==null)return "redirect:/login";
        try{
            // usage-service now verifies the meter and calls alert-service automatically (service-to-service call)
            client.createUsage(token,meterId,consumptionKwh,voltage,current);
            return "redirect:/alerts";
        }catch(Exception e){return error(model,e,session);}
    }

    @GetMapping("/alerts")
    public String alerts(Model model,HttpSession session){
        String token=token(session); if(token==null)return "redirect:/login";
        try{model.addAttribute("alerts",client.alerts(token)); addSession(model,session); return "alerts";}
        catch(Exception e){return error(model,e,session);}
    }

    private String token(HttpSession s){Object v=s.getAttribute("token");return v==null?null:v.toString();}
    private void addSession(Model m,HttpSession s){m.addAttribute("username",s.getAttribute("username"));m.addAttribute("loggedIn",token(s)!=null);}
    private String error(Model m,Exception e,HttpSession s){
        if(e instanceof HttpClientErrorException.Unauthorized){ s.invalidate(); return "redirect:/login"; }   // token expired
        addSession(m,s);m.addAttribute("error","Service request failed: "+e.getMessage());return "error";}
}
