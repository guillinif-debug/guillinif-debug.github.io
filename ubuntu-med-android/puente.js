/* Se agrega al principio de index.html cuando corre dentro de la app de Android.
   Cubre lo que el visor web de Android no hace solo: guardar archivos, copiar y pintar las barras del sistema. */
(()=>{const A=window.UbuntuMedApp;if(!A)return;
/* La pagina lo usa para saber si ya esta instalada */
Object.defineProperty(navigator,'standalone',{value:true});
/* La app ya trae sus archivos: sin este registro no se guardan dos veces */
delete Navigator.prototype.serviceWorker;
const clic=HTMLAnchorElement.prototype.click;
HTMLAnchorElement.prototype.click=function(){if(!this.download||!this.href.startsWith('blob:'))return clic.call(this);const n=this.download;fetch(this.href).then(r=>r.text()).then(t=>A.guardar(n,t))};
Object.defineProperty(navigator,'clipboard',{value:{writeText:async t=>A.copiar(String(t))}});
const g=document.createElement('canvas').getContext('2d',{willReadFrequently:true});let ya;
const pinta=()=>{if(!document.body)return;g.fillStyle=getComputedStyle(document.body).backgroundColor;g.fillRect(0,0,1,1);const[r,v,a]=g.getImageData(0,0,1,1).data,c=r<<16|v<<8|a;if(c!==ya)A.color(ya=c)};
let t1,t2;const luego=()=>{clearTimeout(t1);clearTimeout(t2);t1=setTimeout(pinta,60);t2=setTimeout(pinta,950)};
addEventListener('DOMContentLoaded',()=>{luego();const o=new MutationObserver(luego);for(const e of[document.documentElement,document.body])o.observe(e,{attributes:true})});
matchMedia('(prefers-color-scheme:dark)').addEventListener('change',luego)})();
