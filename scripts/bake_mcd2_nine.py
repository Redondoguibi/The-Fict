#!/usr/bin/env python3
"""Bake authorized MCD2 glTF skeletal meshes and animation clips into CPU-skinned
frame streams understood by Mcd2ExactMeshRenderer. Retains original mesh
triangles and UV coordinates; no voxel approximations or synthetic animation.
Run from The Fict repository root. Requires numpy.
"""
from pathlib import Path
import argparse
import json
import re
import shutil
import struct
import zlib

import numpy as np

SRC = Path("Dungeons (autorizado)")
DEST = Path("src/main/resources/assets/thefict")
CASES = {
    "lootkin": ("Friendlies (texturas talvez)/Crawler-Chestfinder", "SK_Crawler-ChestFinder.glb", "T_Crawler_Chestfinder.png",
                {"idle":"Crawler-ChestFinder_Idle", "walk":"Crawling-ChestFinder_Walk", "action":"Crawler-ChestFinder_Interact"}),
    "prickle": ("Friendlies (texturas talvez)/Puke", "SK_Prickle.glb", "T_Prickle.png",
                {"idle":"Prickle_Idle", "walk":"Prickle_Walk", "action":"Prickle_Barb"}),
    "tuner": ("Friendlies (texturas talvez)/SingingBean", "SK_SingingBean.glb", "M/T_SingingBean_M.png",
              {"idle":"SingingBean_Idle", "walk":"SingingBean_Run", "action":"SingingBean_Hop"}),
    "wobble": ("Friendlies (texturas talvez)/PogoFrog", "SK_Wobble.glb", "T_Wobble.png",
               {"idle":"Wobble_Idle-Passive", "walk":"Wobble_Movement-Passive", "action":"Wobble_Found_V2"}),
    "sentinel": ("Enemies (texturas talvez)/Sentinels/CrestedSentinel", "SK_CrestedSentinel.glb",
                 "../Sentinels_Packed/T_Sentinels_Packed.png",
                 {"idle":"CrestedSentinel_Idle", "walk":"CrestedSentinel_Walk", "action":"CrestedSentinel_Attack", "hurt":"CrestedSentinel_Staggered"}),
    "sprout": ("Enemies (texturas talvez)/Sentinels/FloatySentinel", "SK_FloatySentinel.glb",
               "../Sentinels_Packed/T_Sentinels_Packed.png",
               {"idle":"FloatySentinel_Idle", "walk":"FloatySentinel_Walk", "action":"FloatySentinel_BasicAttack", "hurt":"FloatySentinel_Staggered", "support":"FloatySentinel_Lifelink_Full"}),
    "fusefly": ("Enemies (texturas talvez)/Pufflet", "SK_Pufflet.glb", "T_Pufflet.png",
                {"idle":"Pufflet_Idle_Stage1", "walk":"Pufflet_Walk_Stage1", "action":"Pufflet_Bump_Stage2", "death":"Pufflet_Death", "hurt":"Pufflet_Staggered_Stage3"}),
    "hurler": ("Enemies (texturas talvez)/Bonker", "SK_Bonker.glb", "T_Bonker.png",
               {"idle":"Bonker_Idle", "walk":"Bonker_Chase", "action":"Bonker_CoughUp", "hurt":"Bonker_Staggered"}),
    "roamroot": ("Enemies (texturas talvez)/WellspringRangedFella", "SK_WellspringRanged.glb",
                 "T_Wellspring_Ranged.png",
                 {"idle":"Wellspring_Ranged_Idle", "walk":"Wellspring_Ranged_Walk", "action":"Wellspring_Ranged_RangedAttack", "hurt":"Wellspring_Ranged_Staggered"}),
    "monarch": ("Enemies (texturas talvez)/Bosses/Shade", "SK_ScavengerBoss.glb", "T_Scavenger_Shade.png",
                {"idle":"Shade_Idle", "walk":"Shade_Walk", "death":"Shade_Death",
                 "monarch_sweep":"Shade_MeleeSweep", "monarch_dash":"Shade_DashStrike",
                 "monarch_dash_slash":"Shade_DashStrikeRecovery", "monarch_leap":"Shade_CalamityCombo_Start",
                 "monarch_dive":"Shade_CalamityCombo_Attack1", "monarch_combo_slash":"Shade_CalamityCombo_Attack2",
                 "monarch_combo_dash":"Shade_CalamityCombo_DashAttack", "monarch_second_leap":"Shade_CalamityCombo_FollowStart",
                 "monarch_stomp":"Shade_CalamityCombo_HeelStomp", "monarch_summon":"Shade_Summon",
                 "monarch_clone":"Shade_Clone", "monarch_spawn":"Shade_Spawn"}),
}
DTYPE = {5120:np.dtype('i1'),5121:np.dtype('u1'),5122:np.dtype('<i2'),
         5123:np.dtype('<u2'),5125:np.dtype('<u4'),5126:np.dtype('<f4')}
DIMS = {"SCALAR":1,"VEC2":2,"VEC3":3,"VEC4":4,"MAT4":16}

class GLB:
    def __init__(self, path):
        data = path.read_bytes()
        if data[:4] != b'glTF':
            raise ValueError(f"invalid GLB {path}")
        jlen,jtype = struct.unpack_from('<I4s',data,12)
        assert jtype == b'JSON'
        self.doc=json.loads(data[20:20+jlen])
        off=20+jlen
        blen,btype=struct.unpack_from('<I4s',data,off)
        assert btype==b'BIN\x00'
        self.bin=memoryview(data)[off+8:off+8+blen]
        self.path=path
    def accessor(self,index):
        a=self.doc['accessors'][index]
        if 'sparse' in a:
            raise ValueError('sparse accessor not supported')
        d=DTYPE[a['componentType']]
        count=a['count']; cols=DIMS[a['type']]
        view=self.doc['bufferViews'][a['bufferView']]
        start=view.get('byteOffset',0)+a.get('byteOffset',0)
        stride=view.get('byteStride',d.itemsize*cols)
        arr=np.ndarray((count,cols),dtype=d,buffer=self.bin,
                       offset=start,strides=(stride,d.itemsize)).copy()
        if a.get('normalized',False):
            if np.issubdtype(d,np.integer):
                mx=np.iinfo(d)
                arr=np.maximum(arr.astype(np.float32)/max(mx.max,1), -1)
        return arr

def quat_mat(q):
    x,y,z,w=q / max(np.linalg.norm(q),1.e-12)
    return np.array([
        [1-2*(y*y+z*z),2*(x*y-z*w),2*(x*z+y*w),0],
        [2*(x*y+z*w),1-2*(x*x+z*z),2*(y*z-x*w),0],
        [2*(x*z-y*w),2*(y*z+x*w),1-2*(x*x+y*y),0],
        [0,0,0,1]],dtype=np.float64)

def trs(t,r,s):
    m=quat_mat(r)
    m[:3,:3]*=np.asarray(s,dtype=np.float64)[None,:]
    m[:3,3]=t
    return m

def q_slerp(a,b,t):
    dot=float(np.dot(a,b))
    if dot<0:
        b=-b
        dot=-dot
    if dot>0.9995:
        q=a+(b-a)*t
        return q/max(np.linalg.norm(q),1.e-12)
    theta=np.arccos(np.clip(dot,-1,1))
    return (np.sin((1-t)*theta)*a+np.sin(t*theta)*b)/np.sin(theta)

def positions(glb, timestamp, use_animation=True):
    j=glb.doc
    nodes=j['nodes']
    t=[np.asarray(n.get('translation',[0,0,0]),dtype=np.float64) for n in nodes]
    r=[np.asarray(n.get('rotation',[0,0,0,1]),dtype=np.float64) for n in nodes]
    s=[np.asarray(n.get('scale',[1,1,1]),dtype=np.float64) for n in nodes]
    if use_animation and j.get('animations'):
        a=j['animations'][0]
        inputs=[glb.accessor(q['input']).ravel() for q in a['samplers']]
        outputs=[glb.accessor(q['output']) for q in a['samplers']]
        for channel in a['channels']:
            target=channel['target']
            path=target['path']
            if path not in ('translation','rotation','scale'):
                continue
            node=target['node']
            sam=channel['sampler']; stamps=inputs[sam]; values=outputs[sam]
            ix=int(np.searchsorted(stamps,timestamp,'right'))-1
            ix=int(np.clip(ix,0,len(stamps)-1))
            nxt=min(ix+1,len(stamps)-1)
            mix=0 if nxt==ix or a['samplers'][sam].get('interpolation')=='STEP' else float(np.clip((timestamp-stamps[ix])/max(stamps[nxt]-stamps[ix],1.e-8),0,1))
            v=q_slerp(values[ix].astype(np.float64),values[nxt].astype(np.float64),mix) if path=='rotation' else values[ix]*(1-mix)+values[nxt]*mix
            if path=='translation': t[node]=v
            elif path=='rotation':r[node]=v
            else:s[node]=v
    local=[]
    for i,n in enumerate(nodes):
        if 'matrix' in n:
            local.append(np.asarray(n['matrix'],dtype=np.float64).reshape(4,4).T)
        else:
            local.append(trs(t[i],r[i],s[i]))
    world=[None]*len(nodes)
    def visit(i, parent):
        if world[i] is not None: return
        world[i] = parent@local[i]
        for c in nodes[i].get('children',[]):visit(c,world[i])
    childset={child for n in nodes for child in n.get('children',[])}
    for idx in range(len(nodes)):
        if idx not in childset:visit(idx,np.eye(4))
    meshindex=next(i for i,n in enumerate(nodes) if 'mesh' in n and 'skin' in n)
    meshnode=nodes[meshindex]
    primitive=j['meshes'][meshnode['mesh']]['primitives'][0]
    attrs=primitive['attributes']
    xyz=glb.accessor(attrs['POSITION']).astype(np.float64)
    joints=glb.accessor(attrs['JOINTS_0']).astype(np.int32)
    weights=glb.accessor(attrs['WEIGHTS_0']).astype(np.float64)
    skin=j['skins'][meshnode['skin']]
    ibm=glb.accessor(skin['inverseBindMatrices']).astype(np.float64)
    ibm=ibm.reshape(-1,4,4).transpose(0,2,1)
    mats=np.stack([world[k]@ibm[i] for i,k in enumerate(skin['joints'])])
    # World transformation in the original glTF's coordinate space.
    m0=world[meshindex]
    inv=np.linalg.inv(m0)
    mats=np.einsum('ab,nbc->nac', inv,mats)
    p4=np.concatenate([xyz,np.ones((xyz.shape[0],1))],axis=1)
    selected=mats[joints] 
    transformed=np.einsum('nvij,nj->nvi',selected,p4)
    skinned=(transformed[:,:,:3]*weights[:,:,None]).sum(axis=1)
    return (m0@np.c_[skinned,np.ones(len(skinned))].T).T[:,:3].astype(np.float32)

def sample_duration(glb):
    if not glb.doc.get('animations'):return 0.
    ani=glb.doc['animations'][0]
    return max(float(glb.accessor(s['input'])[-1,0]) for s in ani['samplers'])

def save_mesh(glb,name,folder):
    j=glb.doc
    node=next(n for n in j['nodes'] if 'skin' in n and 'mesh' in n)
    prim=j['meshes'][node['mesh']]['primitives'][0]
    # glTF TEXCOORD_0 and Minecraft's VertexConsumer both use the atlas
    # with V=0 at the top. Flipping V here selects the wrong texture tiles.
    uv=glb.accessor(prim['attributes']['TEXCOORD_0']).astype(np.float32)
    ix=glb.accessor(prim['indices']).ravel().astype(np.int32)
    xyz=positions(glb,0,False)
    folder.mkdir(parents=True,exist_ok=True)
    payload=b'FMB1'+struct.pack('>II',len(uv),len(ix))
    payload+=uv.astype('>f4').tobytes()+ix.astype('>i4').tobytes()
    (folder/(name+'.fmesh')).write_bytes(payload)
    assert ix.max()<len(xyz)
    return ix,len(uv),xyz

def bake_clip(glb, expected_indices, expected_count, dest, fps=20):
    node=next(n for n in glb.doc['nodes'] if 'skin' in n and 'mesh' in n)
    p=glb.doc['meshes'][node['mesh']]['primitives'][0]
    idx=glb.accessor(p['indices']).ravel().astype(np.int32)
    if not np.array_equal(expected_indices,idx):
        raise ValueError(f"Clip vertex indices differ from model: {glb.path}")
    duration=sample_duration(glb)
    frames=max(2,int(np.ceil(duration*fps))+1)
    times=np.linspace(0,duration,frames,dtype=np.float64)
    out=np.stack([positions(glb,float(t)) for t in times])
    if out.shape[1]!=expected_count:
        raise ValueError(f"Clip vertex count differs from model: {glb.path}")
    compressed=zlib.compress(out.astype('>f4').tobytes(),level=6)
    dest.write_bytes(b'FAN1'+struct.pack('>IIf',expected_count,frames,duration)+compressed)
    return frames,duration,len(compressed)

def slug(stem):
    return re.sub(r'[^a-z0-9]+','_',stem.lower()).strip('_')

def bake_monarch_shard(base, folder):
    source = base / 'VFX' / 'SoulShard'
    glb = GLB(source / 'SM_Shade_Projectile_01.glb')
    primitive = glb.doc['meshes'][0]['primitives'][0]
    attrs = primitive['attributes']
    uv = glb.accessor(attrs['TEXCOORD_0']).astype('>f4')
    vertices = glb.accessor(attrs['POSITION'])
    indices = glb.accessor(primitive['indices']).ravel().astype('>i4')
    name = 'monarch_shard'
    (folder / (name + '.fmesh')).write_bytes(
        b'FMB1' + struct.pack('>II', len(uv), len(indices)) + uv.tobytes() + indices.tobytes())
    (folder / (name + '__idle.fanim')).write_bytes(
        b'FAN1' + struct.pack('>IIf', len(uv), 2, 0) + zlib.compress(vertices.astype('>f4').tobytes() * 2))
    texture = source / 'T_Shade_Projectile_01.png'
    (DEST / 'textures' / 'entity' / 'monarch' / 'shard.png').write_bytes(texture.read_bytes())
    (folder / (name + '.json')).write_text(json.dumps({
        'original_model': str(glb.path.relative_to(SRC)),
        'original_texture': str(texture.relative_to(SRC)),
        'roles': {'idle': 'idle'}
    }, indent=2), encoding='utf-8')

def bake_monarch_eyes(texture, destination):
    from PIL import Image
    with Image.open(texture) as color, Image.open(texture.with_name(texture.stem + '_MRES.png')) as material:
        emissive = np.array(color.convert('RGBA'))
        strength = np.asarray(material.getchannel('B'))
        # Minecraft's eyes layer adds RGB to the base color. Bake the
        # original emission strength into RGB so dark pixels stay dark.
        emissive[:, :, :3] = (emissive[:, :, :3].astype(np.uint16) * strength[:, :, None]) // 255
        emissive[:, :, 3] = np.where(strength > 0, emissive[:, :, 3], 0)
        Image.fromarray(emissive).save(destination)

def build(name):
    source_dir,model_file,texture_file,roles=CASES[name]
    base=SRC/source_dir
    model=GLB(base/model_file)
    dest=DEST/'mcd2_mesh'
    indexes, nverts, rest=save_mesh(model,name,dest)
    texture=base/texture_file
    assert texture.is_file(),texture
    texdest=DEST/'textures'/'entity'/name/(name+'.png')
    texdest.parent.mkdir(parents=True,exist_ok=True)
    texdest.write_bytes(texture.read_bytes())
    clips={}
    anim_dir=base/'Animations'
    if not anim_dir.is_dir():
        anim_dir=base/'Animation'
    files=sorted(anim_dir.glob('*.glb'))
    if name == 'monarch':
        files=[file for file in files if file.stem in roles.values()]
    if not files:
        raise ValueError(f"Missing original animation files: {anim_dir}")
    for file in files:
        key=slug(file.stem)
        frames,duration,bytescount=bake_clip(GLB(file),indexes,nverts,dest/(name+'__'+key+'.fanim'))
        clips[key]={"source":str(file.relative_to(SRC)),"frames":frames,"duration":round(duration,6),"bytes":bytescount}
    rolemap={}
    for role,source_stem in roles.items():
        wanted=slug(source_stem)
        if wanted not in clips:raise KeyError((name,role,wanted))
        rolemap[role]=wanted
    manifest={"name":name,"original_model":str((base/model_file).relative_to(SRC)),
              "original_texture":str(texture.relative_to(SRC)),
              "vertices":nverts,"triangles":len(indexes)//3,
              "roles":rolemap,"clips":clips}
    (dest/(name+'.json')).write_text(json.dumps(manifest,indent=2),encoding='utf-8')
    if name == 'monarch':
        bake_monarch_shard(base, dest)
        bake_monarch_eyes(texture, texdest.with_name('eyes.png'))
    print(name, "triangles",len(indexes)//3,"vertices",nverts,"clips",len(clips),
          "rest_bounds",np.min(rest,axis=0).round(3).tolist(),np.max(rest,axis=0).round(3).tolist())
    return manifest

if __name__=='__main__':
    parser=argparse.ArgumentParser()
    parser.add_argument('species',nargs='*',default=list(CASES))
    a=parser.parse_args()
    for name in a.species:
        build(name)
