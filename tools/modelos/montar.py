"""Montar en Blockbench un modelo de caras proyectadas y planos de llama."""
import json, os, sys, time
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blockbench import Blockbench
R = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))).replace(os.sep, "/") + "/"
bb = Blockbench()
def open_project(name):
    if not bb.js("(()=>{const p=ModelProject.all.find(p=>p.name=='%s'); if(p){p.select();return true} return false})()" % name):
        bb.js("Blockbench.read(['%stools/modelos/%s.bbmodel'],{readtype:'text'},f=>loadModelFile(f[0])); 1" % (R, name)); time.sleep(3)
    assert bb.js("Project.name") == name
def build(name, els, groups, display=None, texture=None):
    open_project(name)
    js = """(()=>{ const E=%s; Undo.initEdit({outliner:true,elements:Cube.all,textures:Texture.all}); Project.java_block_version='1.9.0';
Cube.all.slice().forEach(c=>c.remove()); Group.all.slice().forEach(g=>g.remove()); Project.texture_width=16; Project.texture_height=16;
const t=Texture.all[0]; t.fromPath('%scommon/src/main/resources/assets/dojutsu/textures/item/jutsu_3d/%s.png');
t.namespace='dojutsu'; t.folder='item/jutsu_3d'; t.particle=true; t.uv_width=16; t.uv_height=16; t.frame_time=2;
const G={}; %s.forEach(n=>G[n]=new Group({name:n,origin:[8,8,8]}).init());
E.forEach(e=>{ const faces={}; ['north','south','east','west','up','down'].forEach(s=>{ const f=e.faces[s];
 faces[s]= f? {uv:f.uv,rotation:f.rotation||0,texture:t.uuid} : {texture:null}; });
 const r=[0,0,0]; if(e.rot) r['xyz'.indexOf(e.rot[0])]=e.rot[1];
 new Cube({name:e.name,from:e.from,to:e.to,origin:e.rot?e.rot[2]:[8,8,8],rotation:r,shade:false,autouv:0,box_uv:false,faces}).init().addTo(G[e.g]); });
Canvas.updateAll(); Undo.finishEdit('%s'); return Cube.all.length; })()""" % (json.dumps(els), R, texture or name, json.dumps(groups), name)
    n = bb.js(js)
    for slot, d in (display or {}).items(): bb.call("set_display_transform", dict(slot=slot, **d))
    return n
def export(name):
    for c, p in (("java_block", "common/src/main/resources/assets/dojutsu/models/item/jutsu_3d/%s.json"), ("project", "tools/modelos/%s.bbmodel")):
        assert "wrote" in bb.call("export_model", {"codec_id": c, "path": R + p % name, "overwrite": True, "max_content_length": 0})
def shots(out, cams, frame=None, size=470, crop=.5):
    """Fotos sin sombreado (como en el juego desde DJT-301)."""
    from PIL import Image
    prev = bb.js("(()=>{const v=settings.shading.value; settings.shading.set(false); return v})()")
    off = [v["id"] for v in json.loads(bb.call("list_views"))["views"] if v["kind"] == "offscreen"]
    v = off[0] if off else json.loads(bb.call("create_offscreen_view", {}))["view"]["id"]
    ims = []
    try:
        if frame is not None: bb.js("(()=>{const t=Texture.all[0]; t.currentFrame=%d; TextureAnimator.update([t]); return 1})()" % frame)
        time.sleep(.3)
        for p, t in cams:
            bb.call("set_camera_angle", {"view": v, "projection": "perspective", "position": p, "target": t, "max_size": 700}, out + ".tmp.png")
            im = Image.open(out + ".tmp.png").convert("RGBA"); b = Image.new("RGBA", im.size, (120, 160, 215, 255)); b.alpha_composite(im)
            w, h = b.size; c = int(h * crop); ims.append(b.crop((w//2-c, h//2-c, w//2+c, h//2+c)).resize((size, size)).convert("RGB"))
    finally:
        bb.js("(()=>{settings.shading.set(%s); return 1})()" % json.dumps(prev))
    o = Image.new("RGB", (size * min(3, len(ims)), size * -(-len(ims) // 3)))
    for i, im in enumerate(ims): o.paste(im, (i % 3 * size, i // 3 * size))
    if out.endswith(".png"): o.save(out)
    return o


# --- Por pasos, a la vista del usuario (DJT-409): cada llamada anade algo y deja lo demas como este ---
def start(name):
    """Abre la pestana y la deja delante. Si ya existe, la trae sin tocarla."""
    if bb.js("ModelProject.all.some(p=>p.name=='%s')" % name):
        open_project(name)
        return
    bb.call("create_project", {"name": name, "format": "java_block"})
    bb.js("(()=>{Project.java_block_version='1.9.0'; Project.texture_width=16; Project.texture_height=16; return 1})()")


def add(name, group, els):
    """Crea un grupo con sus cubos, aun sin textura. Si el grupo ya existe, falla: podria llevar cambios del usuario."""
    open_project(name)
    return bb.js("""(()=>{ const E=%s; if(Group.all.some(g=>g.name=='%s')) throw 'ya existe el grupo';
Undo.initEdit({outliner:true,elements:[]}); const G=new Group({name:'%s',origin:[8,8,8]}).init(), made=[];
E.forEach(e=>{ const r=[0,0,0]; if(e.rot) r['xyz'.indexOf(e.rot[0])]=e.rot[1];
 made.push(new Cube({name:e.name,from:e.from,to:e.to,origin:e.rot?e.rot[2]:[8,8,8],rotation:r,shade:false,autouv:0,box_uv:false}).init().addTo(G)); });
Canvas.updateAll(); Undo.finishEdit('%s',{outliner:true,elements:made}); return Cube.all.length; })()""" % (json.dumps(els), group, group, group))


def drop(name, group):
    """Quita un grupo para rehacerlo. Solo si es de este chat y el usuario no lo ha tocado."""
    open_project(name)
    return bb.js("""(()=>{ const g=Group.all.find(g=>g.name=='%s'); if(!g) return 0; const n=g.children.slice();
Undo.initEdit({outliner:true,elements:n}); n.forEach(c=>c.remove()); g.remove(); Canvas.updateAll(); Undo.finishEdit('quitar %s',{outliner:true,elements:[]}); return n.length; })()""" % (group, group))


def paint(name, faces, texture=None, folder="item/jutsu_3d"):
    """Pone la textura y la UV de cada cubo, por su nombre. faces: {cubo: {cara: {"uv"}}}; los cubos que no salgan se quedan igual."""
    open_project(name)
    return bb.js("""(()=>{ const F=%s, some=Cube.all.filter(c=>F[c.name]); let t=Texture.all[0];
if(!t) t=new Texture({name:'%s.png'}).add(false);
t.fromPath('%scommon/src/main/resources/assets/dojutsu/textures/%s/%s.png');
t.namespace='dojutsu'; t.folder='%s'; t.particle=true; t.uv_width=16; t.uv_height=16;
Undo.initEdit({elements:some});
some.forEach(c=>{ for(const s in c.faces){ const f=F[c.name][s]; c.faces[s].extend(f?{uv:f.uv,texture:t.uuid}:{texture:null}); } });
Canvas.updateAll(); Undo.finishEdit('textura'); return some.length; })()""" % (json.dumps(faces), texture or name, R, folder, texture or name, folder))


def snapshot(name):
    """Los cubos de la pestana, para saber si el usuario ha tocado algo desde la ultima vez."""
    open_project(name)
    return bb.js("JSON.stringify(Object.fromEntries(Cube.all.map(c=>[c.uuid,[c.name,c.from,c.to,c.origin,c.rotation,"
                 "Object.values(c.faces).map(f=>f.uv),c.parent&&c.parent.name]])))")


# --- Sin quitarle la pestana a nadie (DJT-431) ---
def quietly(name, code, *args):
    """Ejecuta code en la pestana name, que crea si no existe, y vuelve en el acto a la que hubiera delante. args: A[0], A[1]..."""
    return bb.js("""(()=>{ const before=Project, A=%s; let p=ModelProject.all.find(p=>p.name=='%s');
if(p) p.select(); else { newProject(Formats.java_block); Project.name='%s'; Project.java_block_version='1.9.0'; Project.texture_width=16; Project.texture_height=16; }
try { return (()=>{ %s })(); } finally { if(before&&before!==Project) before.select(); } })()""" % (json.dumps(args), name, name, code))


ADD = """const [group,E]=A; if(Group.all.some(g=>g.name==group)) throw 'ya existe el grupo';
Undo.initEdit({outliner:true,elements:[]}); const G=new Group({name:group,origin:[8,8,8]}).init(), made=[];
E.forEach(e=>{ const r=[0,0,0]; if(e.rot) r['xyz'.indexOf(e.rot[0])]=e.rot[1];
 made.push(new Cube({name:e.name,from:e.from,to:e.to,origin:e.rot?e.rot[2]:[8,8,8],rotation:r,shade:false,autouv:0,box_uv:false}).init().addTo(G)); });
Canvas.updateAll(); Undo.finishEdit(group,{outliner:true,elements:made}); return Cube.all.length;"""

PAINT = """const [F,file,folder]=A, some=Cube.all.filter(c=>F[c.name]); let t=Texture.all[0]; if(!t) t=new Texture({name:file+'.png'}).add(false);
t.fromPath('%scommon/src/main/resources/assets/dojutsu/textures/'+folder+'/'+file+'.png');
t.namespace='dojutsu'; t.folder=folder; t.particle=true; t.uv_width=16; t.uv_height=16; Undo.initEdit({elements:some});
some.forEach(c=>{ for(const s in c.faces){ const f=F[c.name][s]; c.faces[s].extend(f?{uv:f.uv,texture:t.uuid}:{texture:null}); } });
Canvas.updateAll(); Undo.finishEdit('textura'); return some.length;""" % R

GROUND = """if(!Project.display_settings.ground) Project.display_settings.ground=new DisplaySlot('ground'); Project.display_settings.ground.extend(A[0]); return 1;"""
DROP = """const g=Group.all.find(g=>g.name==A[0]); if(!g) return 0; const n=g.children.slice(); Undo.initEdit({outliner:true,elements:n});
n.forEach(c=>c.remove()); g.remove(); Canvas.updateAll(); Undo.finishEdit('quitar',{outliner:true,elements:[]}); return n.length;"""
