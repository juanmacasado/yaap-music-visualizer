# SPDX-License-Identifier: GPL-3.0-only
import struct,zipfile,json,hashlib,sys
class Dex:
 def __init__(self,b):
  self.b=b
  self.strings=[self.string(self.u(60)+4*i) for i in range(self.u(56))]
  self.types=[self.strings[self.u(self.u(68)+4*i)] for i in range(self.u(64))]
  self.protos=[]
  for i in range(self.u(72)):
   _,ret,off=struct.unpack_from('<III',b,self.u(76)+i*12)
   args=[] if not off else [self.types[self.h(off+4+j*2)] for j in range(self.u(off))]
   self.protos.append('('+''.join(args)+')'+self.types[ret])
  self.fields=[(self.types[self.h(self.u(84)+8*i)],self.strings[self.u(self.u(84)+8*i+4)],self.types[self.h(self.u(84)+8*i+2)]) for i in range(self.u(80))]
  self.methods=[(self.types[self.h(self.u(92)+8*i)],self.strings[self.u(self.u(92)+8*i+4)],self.protos[self.h(self.u(92)+8*i+2)]) for i in range(self.u(88))]
 def u(self,o):return struct.unpack_from('<I',self.b,o)[0]
 def h(self,o):return struct.unpack_from('<H',self.b,o)[0]
 def leb(self,o):
  n=s=0
  while True:
   c=self.b[o];o+=1;n|=(c&127)<<s;s+=7
   if not c&128:return n,o
 def string(self,o):
  off=self.u(o);_,off=self.leb(off)
  return self.b[off:self.b.index(0,off)].decode('utf-8',errors='replace')
 def classes(self,targets):
  for i in range(self.u(96)):
   at=self.u(100)+32*i;name=self.types[self.u(at)];off=self.u(at+24)
   if name not in targets or not off:continue
   counts=[]
   for _ in range(4):n,off=self.leb(off);counts.append(n)
   fields=[];methods=[]
   for count in counts[:2]:
    idx=0
    for _ in range(count):
     delta,off=self.leb(off);idx+=delta;access,off=self.leb(off)
     fields.append({'name':self.fields[idx][1],'type':self.fields[idx][2],'access':access})
   for count in counts[2:]:
    idx=0
    for _ in range(count):
     delta,off=self.leb(off);idx+=delta;access,off=self.leb(off);code,off=self.leb(off)
     methods.append({'name':self.methods[idx][1],'descriptor':self.methods[idx][2],'access':access,'codeOffset':code})
   yield name,{'fields':fields,'methods':methods}
DEFAULT_TARGETS=['com.android.systemui.'+x for x in [
 'shade.NotificationShadeWindowControllerImpl','shade.NotificationShadeWindowState','shade.NotificationShadeWindowView',
 'scene.ui.view.WindowRootView','media.NotificationMediaManager','statusbar.NotificationMediaManager','biometrics.UdfpsController',
 'media.controls.domain.pipeline.LegacyMediaDataManagerImpl','media.controls.shared.model.MediaData',
 'statusbar.notification.collection.NotifCollection','statusbar.notification.collection.NotificationEntry',
 'biometrics.shared.model.UdfpsOverlayParams','statusbar.phone.ScrimController',
 'keyguard.ui.view.KeyguardRootView']]
def inventory(path, targets=DEFAULT_TARGETS):
 result={}
 with zipfile.ZipFile(path) as z:
  for n in z.namelist():
   if n.endswith('.dex'):
    for name,data in Dex(z.read(n)).classes({'L'+x.replace('.','/')+';' for x in targets}):
     result[name]={'dex':n,**data}
 with open(path,'rb') as f: sha=hashlib.file_digest(f,'sha256').hexdigest()
 return {'sha256':sha,'classes':result}
if __name__=='__main__':
 print(json.dumps(inventory(sys.argv[1]),indent=2))
