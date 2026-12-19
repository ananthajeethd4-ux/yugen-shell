"""YŪGEN Desktop — a normal, reversible Windows/Linux launcher window."""
from __future__ import annotations
import datetime as dt
import platform
from pathlib import Path
import tkinter as tk
from tkinter import messagebox, simpledialog, filedialog
from PIL import ImageTk, ImageEnhance
import appearance as look
import time
from core import App, assistant_name, command, data_dir, discover_apps, launch
from vault import atomic_save, decrypt, encrypt, MAX_TEXT

BG="#0d1110"; PANEL="#1c2320"; BORDER="#343d37"; FG="#f1f3ef"; MUTED="#a7b1aa"; ACC="#c1d4bd"

class Yugen:
    def __init__(self, root):
        self.root=root
        root.title("YŪGEN Shell · Desktop")
        root.configure(bg=BG)
        root.geometry("1100x720")
        root.minsize(700,560)
        self.assistant_name=assistant_name(); self.mode="BUILD"; self.deadline=0; self.apps=discover_apps(); self.screen="home"
        self.vault_path=data_dir()/"notes.yugen"
        self.appearance_path=data_dir()/"appearance.json"; self.photo_path=data_dir()/"wallpaper.jpg"; self.look=look.load(self.appearance_path)
        self.vault_window=None
        self.last_activity=0
        self.clock=tk.StringVar(); self.date=tk.StringVar(); self.focus=tk.StringVar()
        self.log_lines=["YŪGEN Desktop 0.8 · type help"]
        self.shell=tk.Frame(root,bg=BG);self.shell.pack(fill="both",expand=True,padx=30,pady=25)
        header=tk.Frame(self.shell,bg=BG);header.pack(fill="x",pady=(0,22))
        self.label(header,"Y Ū G E N",size=20,bold=True).pack(side="left")
        self.label(header,platform.system().upper()+"  /  DESKTOP",MUTED,size=10).pack(side="right")
        self.nav=tk.Frame(self.shell,bg=BG);self.nav.pack(fill="x",pady=(0,18))
        for name,cmd in [("Home",self.home),("Apps",self.app_view),("Terminal",self.terminal),("Control deck",self.control),("Recall",self.recall),("Appearance",self.appearance)]:
            self.button(self.nav,name,cmd).pack(side="left",padx=(0,7))
        self.body=tk.Frame(self.shell,bg=BG);self.body.pack(fill="both",expand=True)
        root.bind("<Control-k>",lambda e:self.terminal())
        root.bind("<Escape>",lambda e:self.home())
        root.protocol("WM_DELETE_WINDOW",self.close)
        self.home();self.tick()
    def label(self,parent,text="",color=FG,size=13,bold=False,var=None,bg=BG):
        return tk.Label(parent,text=text,textvariable=var,fg=color,bg=bg,font=("Arial",size,"bold" if bold else "normal"),anchor="w")
    def button(self,parent,text,func,color=FG):
        return tk.Button(parent,text=text,command=func,bg=PANEL,fg=color,activebackground=ACC,activeforeground=BG,relief="flat",bd=0,padx=14,pady=10,font=("Arial",11),cursor="hand2",highlightthickness=1,highlightbackground=BORDER)
    def card(self,parent):
        return tk.Frame(parent,bg=PANEL,padx=20,pady=18,highlightthickness=1,highlightbackground=BORDER)
    def clear(self,name):
        self.screen=name
        for w in self.body.winfo_children(): w.destroy()
    def home(self):
        self.clear("home")
        top=tk.Canvas(self.body,bg=BG,height=205,highlightthickness=0);top.pack(fill="x")
        self.home_canvas=top
        image=ImageEnhance.Brightness(look.wallpaper(self.look,self.photo_path,1250,205)).enhance(.52)
        self.wall_image=ImageTk.PhotoImage(image);top.create_image(0,0,image=self.wall_image,anchor="nw")
        self.date_item=top.create_text(25,25,text=self.date.get(),anchor="nw",fill=MUTED,font=("Arial",15))
        self.clock_item=top.create_text(20,45,text=self.clock.get(),anchor="nw",fill=FG,font=("Arial",70))
        top.create_text(25,163,text="MODE  /  "+self.mode,anchor="nw",fill=ACC,font=("Arial",12,"bold"))
        stats=self.card(self.body);stats.pack(fill="x",pady=25)
        self.label(stats,"Focus",MUTED,12,bg=PANEL).pack(anchor="w")
        self.label(stats,var=self.focus,size=28,bg=PANEL).pack(anchor="w")
        buttons=tk.Frame(self.body,bg=BG);buttons.pack(fill="x")
        for label,func in [("⌘   Applications",self.app_view),(">_   Terminal",self.terminal),("◉   "+self.assistant_name,self.assistant),("◇   Recall",self.recall)]:
            self.button(buttons,label,func,look.COLORS[self.look["icon"]]).pack(side="left",expand=True,fill="x",padx=(0,8))
        self.label(self.body,"Ctrl + K    Terminal     ·     Esc    Home",MUTED,11).pack(anchor="w",pady=25)
    def appearance(self):
        self.clear("appearance");self.label(self.body,"Appearance",size=26,bold=True).pack(anchor="w")
        preview=self.card(self.body);preview.pack(fill="x",pady=8)
        image=look.wallpaper(self.look,self.photo_path,850,110)
        self.preview_image=ImageTk.PhotoImage(image);tk.Label(preview,image=self.preview_image,bg=PANEL).pack(fill="x")
        self.label(preview,"⌘     >_     ◉     ◇",look.COLORS[self.look["icon"]],26,bg=PANEL).pack(anchor="w",pady=5)
        def set_option(key,value):
            updated=dict(self.look);updated[key]=value
            try:look.save(self.appearance_path,updated)
            except OSError:messagebox.showerror("Appearance","Cannot save preferences.",parent=self.root);return
            self.look=updated;self.appearance()
        self.label(self.body,"Wallpaper",size=15,bold=True).pack(anchor="w")
        row=tk.Frame(self.body,bg=BG);row.pack(fill="x",pady=8)
        for name in look.WALLS:
            self.button(row,("✓ " if self.look["wall"]==name else "")+name,lambda n=name:set_option("wall",n)).pack(side="left",padx=(0,5))
        def choose():
            file=filedialog.askopenfilename(parent=self.root,filetypes=[("Images","*.jpg *.jpeg *.png *.webp"),("All files","*")])
            if not file:return
            try:look.import_photo(Path(file),self.photo_path)
            except Exception:messagebox.showerror("Wallpaper","Unable to read this image (maximum 25 MP).",parent=self.root);return
            set_option("wall","Custom photo")
        self.button(self.body,"Choose photo",choose).pack(anchor="w")
        if self.photo_path.exists() and self.look["wall"]!="Custom photo":
            self.button(self.body,"Use saved photo",lambda:set_option("wall","Custom photo")).pack(anchor="w",pady=5)
        self.label(self.body,"Icon color",size=15,bold=True).pack(anchor="w",pady=(14,0))
        colors=tk.Frame(self.body,bg=BG);colors.pack(fill="x",pady=8)
        for name,color in look.COLORS.items():
            self.button(colors,("✓ " if self.look["icon"]==name else "")+name,lambda n=name:set_option("icon",n),color).pack(side="left",padx=(0,5))
        self.label(self.body,"Changes only this launcher window. Your operating system wallpaper and app icons are untouched.",MUTED,10).pack(anchor="w",pady=8)
    def app_view(self,query=""):
        self.clear("apps")
        self.label(self.body,"Applications",size=26,bold=True).pack(anchor="w")
        q=tk.StringVar(value=query)
        entry=tk.Entry(self.body,textvariable=q,bg=PANEL,fg=FG,insertbackground=FG,relief="flat",font=("Arial",15))
        entry.pack(fill="x",ipady=10,pady=12)
        list_frame=tk.Frame(self.body,bg=BG);list_frame.pack(fill="both",expand=True)
        ls=tk.Listbox(list_frame,bg=PANEL,fg=FG,selectbackground=ACC,selectforeground=BG,relief="flat",font=("Arial",14),highlightthickness=0,activestyle="none")
        sc=tk.Scrollbar(list_frame,command=ls.yview);ls.configure(yscrollcommand=sc.set);sc.pack(side="right",fill="y");ls.pack(side="left",fill="both",expand=True)
        filtered=[]
        def refresh(*_):
            filtered[:]=[a for a in self.apps if q.get().casefold() in a.name.casefold()]
            ls.delete(0,"end")
            for a in filtered:ls.insert("end","  "+a.name)
        def selected(*_):
            ids=ls.curselection()
            if ids:self.launch(filtered[ids[0]])
        q.trace_add("write",refresh);refresh();ls.bind("<Double-Button-1>",selected);ls.bind("<Return>",selected)
        self.button(self.body,"Open selected",selected).pack(anchor="e",pady=8)
        self.button(self.body,"Refresh applications",lambda:self.refresh_apps(q.get())).pack(anchor="w")
        entry.focus_set()
    def refresh_apps(self,q):
        self.apps=discover_apps();self.app_view(q)
    def launch(self,app):
        if "camera" in app.name.casefold() and not messagebox.askyesno("Open camera?","Open this external camera app? Its own permissions apply.",parent=self.root):return
        try:launch(app)
        except (OSError,RuntimeError) as ex:messagebox.showerror("Unable to open",str(ex),parent=self.root)
    def terminal(self):
        self.clear("terminal");self.label(self.body,"Local shell",size=26,bold=True).pack(anchor="w")
        self.label(self.body,"Allowlisted launcher commands · no arbitrary system shell",MUTED,11).pack(anchor="w",pady=6)
        self.output=tk.Text(self.body,bg=PANEL,fg=ACC,relief="flat",font=("Courier",12),height=12,padx=15,pady=15,wrap="word")
        self.output.pack(fill="both",expand=True,pady=12);self.render_log()
        row=tk.Frame(self.body,bg=BG);row.pack(fill="x")
        self.label(row,"user@yugen:~$ ",ACC,11).pack(side="left")
        field=tk.Entry(row,bg=PANEL,fg=FG,insertbackground=FG,relief="flat",font=("Courier",13));field.pack(side="left",fill="x",expand=True,ipady=12)
        def run(*_):
            raw=field.get();field.delete(0,"end");self.execute(raw)
        field.bind("<Return>",run);self.button(row,"Run",run).pack(side="left",padx=8);field.focus_set()
    def render_log(self):
        if self.screen=="terminal":
            self.output.configure(state="normal");self.output.delete("1.0","end");self.output.insert("1.0","\n\n".join(self.log_lines));self.output.see("end");self.output.configure(state="disabled")
    def log(self,text):
        self.log_lines=(self.log_lines+[text])[-30:];self.render_log()
    def execute(self,raw):
        op,arg=command(raw)
        if op=="empty":return
        if op=="clear":self.log_lines=[];self.render_log();return
        if op=="help":self.log("help · status · apps · open NAME · find NAME · focus MIN · focus stop · mode study/build/founder · quick · recall · assistant · appearance · home · clear")
        elif op=="status":self.log(f"{platform.system()} · {self.mode} · {self.focus.get()}")
        elif op=="home":self.home()
        elif op=="apps":self.app_view()
        elif op=="find":self.app_view(arg)
        elif op=="open":
            matches=[a for a in self.apps if a.name.casefold()==arg.casefold()]
            if len(matches)==1:self.launch(matches[0]);self.log("Launch requested.")
            else:self.app_view(arg)
        elif op=="focus":self.deadline=0 if arg=="stop" else time.monotonic()+60*int(arg);self.tick_state();self.log(self.focus.get())
        elif op=="mode":self.mode=arg.upper();self.log("Mode "+self.mode)
        elif op=="quick":self.control()
        elif op=="recall":self.recall()
        elif op=="assistant":self.assistant()
        elif op=="appearance":self.appearance()
        else:self.log("Unknown command. Type help.")
    def control(self):
        self.clear("quick");self.label(self.body,"Control deck",size=27,bold=True).pack(anchor="w")
        self.label(self.body,"Native desktop settings remain under your operating system’s control.",MUTED,12).pack(anchor="w",pady=6)
        card=self.card(self.body);card.pack(fill="x",pady=18)
        self.label(card,"Focus",size=14,bg=PANEL).pack(anchor="w")
        self.label(card,var=self.focus,size=35,bg=PANEL).pack(anchor="w",pady=6)
        row=tk.Frame(card,bg=PANEL);row.pack(fill="x")
        for m in (25,50):self.button(row,f"{m} min",lambda m=m:self.execute(f"focus {m}")).pack(side="left",padx=(0,5))
        self.button(row,"Stop",lambda:self.execute("focus stop")).pack(side="left")
        row2=tk.Frame(self.body,bg=BG);row2.pack(fill="x",pady=8)
        for a in self.apps:
            if a.kind in {"settings","folder","url"}:self.button(row2,a.name,lambda a=a:self.launch(a)).pack(side="left",padx=(0,8))
        self.label(self.body,"Privacy: no background microphone, camera or screen capture.",MUTED,12).pack(anchor="w",pady=10)
    def assistant(self):
        self.clear("assistant");self.label(self.body,self.assistant_name,size=27,bold=True).pack(anchor="w")
        self.label(self.body,"Local text commands. Voice recognition is not yet implemented.",MUTED,12).pack(anchor="w",pady=8)
        self.button(self.body,"Open terminal",self.terminal).pack(anchor="w",pady=12)
    def recall(self):
        if self.vault_window is not None:
            self.vault_window.lift();return
        create=not self.vault_path.exists()
        password=simpledialog.askstring("Recall","Create a password (12+ characters)" if create else "Enter your Recall password",show="*",parent=self.root)
        if not password:return
        if len(password)<12:messagebox.showerror("Recall","Password must have at least 12 characters.",parent=self.root);return
        if create:
            other=simpledialog.askstring("Recall","Confirm password",show="*",parent=self.root)
            if other!=password:messagebox.showerror("Recall","Passwords do not match.",parent=self.root);return
        try:
            if not create and self.vault_path.stat().st_size>MAX_TEXT+50:raise ValueError("Vault too large")
            notes="" if create else decrypt(self.vault_path.read_bytes(),password)
        except Exception:
            messagebox.showerror("Recall","Cannot unlock. Wrong password or damaged vault.",parent=self.root);return
        win=tk.Toplevel(self.root);self.vault_window=win;win.title("YŪGEN / Recall");win.configure(bg=BG);win.geometry("680x460");win.transient(self.root)
        self.label(win,"Recall · local encrypted notes",size=20,bold=True).pack(anchor="w",padx=16,pady=15)
        editor=tk.Text(win,bg=PANEL,fg=FG,insertbackground=FG,wrap="word",relief="flat",font=("Arial",13));editor.pack(fill="both",expand=True,padx=16);editor.insert("1.0",notes)
        status=self.label(win,"Locks after 2 minutes of inactivity. Save before closing.",color=MUTED,size=10);status.pack(anchor="w",padx=16,pady=5)
        def lock():
            nonlocal password,notes
            password="";notes="";editor.delete("1.0","end");self.vault_window=None;win.destroy()
        def save():
            try:atomic_save(self.vault_path,encrypt(editor.get("1.0","end-1c"),password));status.configure(text="Encrypted notes saved.")
            except Exception:status.configure(text="Save failed; notes remain open.")
        row=tk.Frame(win,bg=BG);row.pack(fill="x",padx=16,pady=12);self.button(row,"Save encrypted notes",save).pack(side="left");self.button(row,"Lock",lock).pack(side="right")
        self.last_activity=time.monotonic()
        def activity(_=None):self.last_activity=time.monotonic()
        win.bind("<KeyPress>",activity);win.bind("<ButtonPress>",activity)
        def idle():
            if self.vault_window is not win:return
            if time.monotonic()-self.last_activity>=120:lock()
            else:win.after(1000,idle)
        self.lock_vault=lock;win.protocol("WM_DELETE_WINDOW",lock);win.after(1000,idle);editor.focus_set()
    def tick_state(self):
        now=dt.datetime.now();self.clock.set(now.strftime("%H:%M"));self.date.set(now.strftime("%A, %d %B"))
        if self.screen=="home" and hasattr(self,"home_canvas"):
            self.home_canvas.itemconfigure(self.clock_item,text=self.clock.get());self.home_canvas.itemconfigure(self.date_item,text=self.date.get())
        seconds=max(0,int(self.deadline-time.monotonic()+.999))
        self.focus.set(f"{seconds//60:02d}:{seconds%60:02d}" if seconds else "Ready")
    def tick(self):
        self.tick_state();self.root.after(1000,self.tick)
    def close(self):
        if self.vault_window is not None:self.lock_vault()
        self.root.destroy()

if __name__=="__main__":
    root=tk.Tk();Yugen(root);root.mainloop()
