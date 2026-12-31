// Fills two gaps in this older engine that YouTube's embedded player relies on.
window.eval(`(function(){
  if(!window.queueMicrotask)window.queueMicrotask=function(f){Promise.resolve().then(f).catch(function(e){setTimeout(function(){throw e})})};
  // The page calls writeEmbed() straight away, but here it is defined a moment later. Remember the call and make it then.
  var real,asked=false;
  Object.defineProperty(window,'writeEmbed',{configurable:true,enumerable:true,
    get:function(){return real||function(){asked=true}},
    set:function(f){real=f;if(asked){asked=false;setTimeout(f,0)}}});
})()`);
