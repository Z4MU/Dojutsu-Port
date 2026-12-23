"""Monta la Bala de llama de dragon (DJT-259) en Blockbench y exporta sus fotogramas.

    py -3 tools/modelos/fire_dragon_flame_bullet_piezas.py

Con turno de Blockbench. La onda recorre el cuerpo en FRAMES posiciones: la 0 es el modelo base (y el .bbmodel); las
demas, <nombre>_<f>.json, que el juego elige con custom_model_data 10000 + pergamino * 10 + f.
"""
import math
def R(a,b,c,d): return [a/8,b/8,c/8,d/8]
def piezas(phase=0.0, A=4.3, L=27.0):
    els=[]
    def add(g,n,f,t,faces,rot=None): els.append(dict(g=g,name=n,**{"from":[round(v,3) for v in f],"to":[round(v,3) for v in t]},rot=rot,faces=faces))
    ZN=15.0                                   # donde el cuello entra en la cabeza
    env=lambda s:min(1,s/7)*(1-.45*max(0,(s-20)/9))   # el cuello sale recto; la cola vuelve hacia el eje
    cy=lambda s:8+A*env(s)*math.sin(2*math.pi*s/L-phase)
    cx=lambda s:8+1.6*env(s)*math.sin(2*math.pi*s/L-phase+1.3)
    def ang(s):
        sl=(cy(s-.5)-cy(s+.5)); a=-math.degrees(math.atan(sl)); return max(-45,min(45,round(a/22.5)*22.5))
    # --- cuerpo: tramos solapados; s = distancia por detras de la nuca
    W=[7.2,7.4,7.4,7.4,7.2,6.8,5.8,4.6,3.4]; step=2.75
    H=[0,2,1,0,2,1,0,2,1]; HH=[4.5,6.5,4,7,4.5,6,4.5,4.5,3.5]
    for i,w in enumerate(W):
        s=1.2+i*step; z=ZN-s; x,y,a=cx(s),cy(s),ang(s); ln=step/math.cos(math.radians(a))+1.5
        piv=[round(x,3),round(y,3),round(z,3)]; rot=["x",a,piv] if a else None
        U=64-2*(s+ln/2+.5); V=8
        for k,(ww,hh) in enumerate(((w,w*.72),(w*.72,w))):
            u0,u1=max(0,U),min(64,U+2*ln)
            fs={"west":{"uv":R(u0,V-hh,u1,V+hh)},"east":{"uv":R(u1,V-hh,u0,V+hh)},
                "up":{"uv":R(64+u0,V-ww,64+u1,V+ww),"rotation":90},"down":{"uv":R(64+u0,V-ww,64+u1,V+ww),"rotation":270},
                "north":{"uv":R(48+12-ww,28-hh,48+12+ww,28+hh)},"south":{"uv":R(48+12-ww,28-hh,48+12+ww,28+hh)}}
            add("cuerpo","tramo_%d%s"%(i,"ab"[k]),[x-ww/2,y-hh/2,z-ln/2],[x+ww/2,y+hh/2,z+ln/2],fs,rot)
        # lomo: picos sueltos y desiguales, de canto y (uno si, uno no) de cara a quien lanza
        o=16*H[i]; h=HH[i]; ln2=4.2+(i%2)
        add("lomo","pico_%d"%i,[x,y+w/2-.4,z-ln2/2],[x,y+w/2-.4+h,z+ln2/2],{"west":{"uv":R(o+16,64,o,80)},"east":{"uv":R(o,64,o+16,80)}},rot)
        if i%2:
            add("lomo","pico_cara_%d"%i,[x-3,y+w/2-.6,z],[x+3,y+w/2-.6+h*.85,z],{"south":{"uv":R(o,64,o+16,80)},"north":{"uv":R(o+16,64,o,80)}},rot)
    # --- cola: cuatro lenguas
    s=1.2+(len(W)-1)*step+1; x,y,z=cx(s),cy(s),ZN-s
    def tongue(k,x,y,z,l,w,plane,rot=None,g="cola"):
        o=48+32*k; a,b=R(o,64,o+32,80),R(o+32,64,o,80)
        r=[*rot,[round(x,3),round(y,3),round(z,3)]] if rot else None
        if plane=="x": add(g,"lengua_%d"%len(els),[x,y-w/2,z-l],[x,y+w/2,z],{"west":{"uv":a},"east":{"uv":b}},r)
        else: add(g,"lengua_%d"%len(els),[x-w/2,y,z-l],[x+w/2,y,z],{"up":{"uv":a,"rotation":90},"down":{"uv":a,"rotation":270}},r)
    tongue(0,x,y,z+1,7.5,5,"x"); tongue(1,x,y+.8,z+1,7.5,4.5,"x",("x",22.5)); tongue(1,x,y-.8,z+1,7,4.5,"x",("x",-22.5)); tongue(1,x,y,z+1,7,6,"y")
    # --- cabeza: estrecha y larga, sin cuernos ni bigotes. bola_* = hitbox (12.3 x 1.3 / 16 = 1.0)
    def head(n,f,t,rot=None,g="cabeza",only=None):
        Z=lambda z:2*(z-12); Y=lambda y:40-2*(y-2); X=lambda x:2*(x-2)
        fs={"west":{"uv":R(Z(f[2]),Y(t[1]),Z(t[2]),Y(f[1]))},"east":{"uv":R(Z(t[2]),Y(t[1]),Z(f[2]),Y(f[1]))},
            "south":{"uv":R(48+X(f[0]),Y(t[1]),48+X(t[0]),Y(f[1]))},"north":{"uv":R(48+X(t[0]),Y(t[1]),48+X(f[0]),Y(f[1]))},
            "up":{"uv":R(72+X(f[0]),16+Z(f[2]),72+X(t[0]),16+Z(t[2]))},"down":{"uv":R(72+X(f[0]),16+Z(t[2]),72+X(t[0]),16+Z(f[2]))}}
        add(g,n,f,t,fs,rot)
    head("bola_craneo",[3.5,5,14.5],[12.5,12,22]); head("frente",[4.5,12,15],[11.5,13,21])
    head("bola_mejilla_d",[12.5,6,15.5],[14.15,10,20]); head("bola_mejilla_i",[1.85,6,15.5],[3.5,10,20])
    head("hocico_1",[4.75,7.75,22],[11.25,11,26]); head("hocico_2",[5.25,7.75,26],[10.75,10.25,30.5]); head("puente",[6.5,11,21.5],[9.5,12,27]); head("nariz",[6,10.25,28.25],[10,11,30.75])
    J=["x",22.5,[8,6,21]]
    head("mandibula",[5,4.25,20.5],[11,6,26],J); head("menton",[5.75,4.25,26],[10.25,5.75,29.25],J)
    add("cabeza","boca",[5,5.75,21.5],[11,7.8,23],{"south":{"uv":R(96,20,112,30)},"west":{"uv":R(96,18,100,22)},"east":{"uv":R(96,18,100,22)}})
    add("cabeza","paladar",[5.3,7.6,22.5],[10.7,7.7,30],{"down":{"uv":R(97,18,111,24)}}); add("cabeza","lengua",[6,6,21.5],[10,6.15,28],{"up":{"uv":R(97,24,111,32)}},J)
    T=R(96,32,112,38); TI=R(96,38,112,32)
    for sx in (5.2,10.8): add("cabeza","dientes_%d"%len(els),[sx,5.75,22.5],[sx,7.9,30.4],{"west":{"uv":T},"east":{"uv":T}}); add("cabeza","dientes_%d"%len(els),[sx+(.4 if sx<8 else -.4),5.9,22.5],[sx+(.4 if sx<8 else -.4),7.7,29.1],{"west":{"uv":TI},"east":{"uv":TI}},J)
    add("cabeza","dientes_f",[5.3,5.5,30.4],[10.7,7.9,30.4],{"south":{"uv":R(96,32,107,38)},"north":{"uv":R(96,32,107,38)}}); add("cabeza","dientes_g",[5.8,5.6,29.2],[10.2,7.4,29.2],{"south":{"uv":R(99,38,108,32)},"north":{"uv":R(99,38,108,32)}},J)
    # ojos blancos rasgados: el dibujo baja hacia el morro; de lado y de frente
    E,EM=R(112,16,120,21),R(120,16,112,21)
    add("cabeza","ojo_d",[12.6,9.6,17.75],[12.6,12.1,21.75],{"east":{"uv":EM},"west":{"uv":E}}); add("cabeza","ojo_i",[3.4,9.6,17.75],[3.4,12.1,21.75],{"west":{"uv":E},"east":{"uv":EM}})
    add("cabeza","ojo_fd",[9,10.1,22.1],[12.6,12.35,22.1],{"south":{"uv":EM},"north":{"uv":E}}); add("cabeza","ojo_fi",[3.4,10.1,22.1],[7,12.35,22.1],{"south":{"uv":E},"north":{"uv":EM}})
    # perilla, mejillas y nuca: lenguas cortas hacia atras
    tongue(0,8,4.6,27,7.5,4,"x",("x",-45),"cabeza")
    for q,m in ((1,1),(-1,0)): tongue(m,8+q*4.8,10,17,7.5,4.5,"x",("y",-22.5*q),"cabeza"); tongue(1-m,8+q*4.8,7,17,6.5,4,"x",("y",-45*q),"cabeza")
    tongue(1,8,11.6,15.6,8,5,"x",("x",22.5),"cabeza"); tongue(0,5.7,11.2,15.6,6.5,4,"x",("x",22.5),"cabeza"); tongue(1,10.3,11.2,15.6,6.5,4,"x",("x",22.5),"cabeza")
    return els


FRAMES = 8
NAME = "fire_dragon_flame_bullet"
# pivote en el centro de las bola_* (x 8, y 8.5, z 18.25)
DISPLAY = {"ground": {"rotation": [0, 0, 0], "translation": [0, -0.65, -13.325], "scale": [1.3] * 3}}

if __name__ == "__main__":
    from montar import R as ROOT, bb, build, export
    for f in list(range(1, FRAMES)) + [0]:
        build(NAME, piezas(2 * math.pi * f / FRAMES), ["cuerpo", "lomo", "cola", "cabeza"], DISPLAY)
        if f:
            path = ROOT + "common/src/main/resources/assets/dojutsu/models/item/jutsu_3d/%s_%d.json" % (NAME, f)
            assert "wrote" in bb.call("export_model", {"codec_id": "java_block", "path": path, "overwrite": True, "max_content_length": 0})
        else:
            export(NAME)
