// Fills two gaps in this older engine that YouTube's embedded player relies on.
window.eval(`(function(){
  if(!window.queueMicrotask)window.queueMicrotask=function(f){Promise.resolve().then(f).catch(function(e){setTimeout(function(){throw e})})};
  // The page calls writeEmbed() straight away, but here it is defined a moment later. Remember the call and make it then.
  var real,asked=false;
  Object.defineProperty(window,'writeEmbed',{configurable:true,enumerable:true,
    get:function(){return real||function(){asked=true}},
    set:function(f){real=f;if(asked){asked=false;setTimeout(f,0)}}});
})()`);

// Reports how the video is doing, so problems on the TV can be found.
var lastLine='';
setInterval(function(){try{
  var v=document.querySelector('video'),q=v&&v.getVideoPlaybackQuality&&v.getVideoPlaybackQuality(),e=document.querySelector('.ytp-error'),b=v&&v.buffered.length?Math.round(v.buffered.end(v.buffered.length-1)):0;
  var s=v?'t'+Math.round(v.currentTime)+' '+v.videoWidth+'x'+v.videoHeight+' ready'+v.readyState+' net'+v.networkState+' err'+(v.error?v.error.code+' '+v.error.message:0)+' buf'+b+(q?' frames'+q.totalVideoFrames+' dropped'+q.droppedVideoFrames:'')+(v.paused?' paused':''):'no video';
  s+=' ad'+(document.querySelector('.ad-showing')?1:0)+' h264:'+(window.MediaSource&&MediaSource.isTypeSupported('video/mp4; codecs="avc1.4d401e"'))+' aac:'+(window.MediaSource&&MediaSource.isTypeSupported('audio/mp4; codecs="mp4a.40.2"'));
  if(e)s+=' SAYS '+e.innerText.replace(/\s+/g,' ').slice(0,160);
  if(s!==lastLine){lastLine=s;parent.postMessage({yt1:s},'*')}
}catch(x){parent.postMessage({yt1:'x '+x},'*')}},8000);
