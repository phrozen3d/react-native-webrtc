package com.oney.WebRTCModule;

import android.content.Context;
import android.graphics.SurfaceTexture;
import android.util.Log;
import android.view.TextureView;

import org.webrtc.EglBase;
import org.webrtc.EglRenderer;
import org.webrtc.GlRectDrawer;
import org.webrtc.Logging;
import org.webrtc.RendererCommon;
import org.webrtc.ThreadUtils;
import org.webrtc.VideoFrame;
import org.webrtc.VideoSink;

/**
 * TextureView-based video renderer that supports proper rotation transforms.
 * Unlike SurfaceView, TextureView can be properly rotated using standard Android transforms.
 */
public class TextureViewRenderer extends TextureView implements VideoSink, TextureView.SurfaceTextureListener {
    private static final String TAG = "TextureViewRenderer";
    private final EglRenderer eglRenderer;
    private RendererCommon.RendererEvents rendererEvents;
    private RendererCommon.ScalingType scalingType = RendererCommon.ScalingType.SCALE_ASPECT_FIT;
    private boolean mirror = false;
    private boolean eglSurfaceCreated = false;

    public TextureViewRenderer(Context context) {
        super(context);
        this.eglRenderer = new EglRenderer("TextureViewRenderer");
        setSurfaceTextureListener(this);
    }

    public void init(EglBase.Context sharedContext, RendererCommon.RendererEvents rendererEvents) {
        this.rendererEvents = rendererEvents;
        eglRenderer.init(sharedContext, EglBase.CONFIG_PLAIN, new GlRectDrawer());

        // If surface is already available, create EGL surface immediately
        if (isAvailable()) {
            Log.d(TAG, "Surface already available in init(), creating EGL surface");
            eglRenderer.createEglSurface(getSurfaceTexture());
            eglSurfaceCreated = true;
        } else {
            Log.d(TAG, "Surface not yet available in init(), will create when available");
        }
    }

    public void release() {
        eglRenderer.release();
    }

    public void setMirror(boolean mirror) {
        this.mirror = mirror;
        eglRenderer.setMirror(mirror);
    }

    public void setScalingType(RendererCommon.ScalingType scalingType) {
        this.scalingType = scalingType;
        // EglRenderer doesn't have setScalingType, we'll handle it in layout
    }

    public void setScalingType(RendererCommon.ScalingType scalingTypeMatchOrientation,
                               RendererCommon.ScalingType scalingTypeMismatchOrientation) {
        this.scalingType = scalingTypeMatchOrientation;
        // EglRenderer doesn't have setScalingType, we'll handle it in layout
    }

    public void setFpsReduction(float fps) {
        eglRenderer.setFpsReduction(fps);
    }

    public void disableFpsReduction() {
        eglRenderer.disableFpsReduction();
    }

    public void pauseVideo() {
        eglRenderer.pauseVideo();
    }

    public void addFrameListener(EglRenderer.FrameListener listener, float scale) {
        eglRenderer.addFrameListener(listener, scale);
    }

    public void removeFrameListener(EglRenderer.FrameListener listener) {
        eglRenderer.removeFrameListener(listener);
    }

    public void clearImage() {
        eglRenderer.clearImage();
    }

    @Override
    public void onFrame(VideoFrame frame) {
        eglRenderer.onFrame(frame);
    }

    @Override
    public void onSurfaceTextureAvailable(SurfaceTexture surface, int width, int height) {
        ThreadUtils.checkIsOnMainThread();
        Log.d(TAG, "onSurfaceTextureAvailable: " + width + "x" + height);
        if (!eglSurfaceCreated) {
            eglRenderer.createEglSurface(surface);
            eglSurfaceCreated = true;
        }
    }

    @Override
    public void onSurfaceTextureSizeChanged(SurfaceTexture surface, int width, int height) {
        ThreadUtils.checkIsOnMainThread();
        // EglRenderer handles size changes internally
    }

    @Override
    public boolean onSurfaceTextureDestroyed(SurfaceTexture surface) {
        ThreadUtils.checkIsOnMainThread();
        Log.d(TAG, "onSurfaceTextureDestroyed");
        eglSurfaceCreated = false;
        final java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
        eglRenderer.releaseEglSurface(new Runnable() {
            @Override
            public void run() {
                latch.countDown();
            }
        });
        ThreadUtils.awaitUninterruptibly(latch);
        return true;
    }

    @Override
    public void onSurfaceTextureUpdated(SurfaceTexture surface) {
    }

    // Dummy methods for compatibility with SurfaceViewRenderer API
    public void setZOrderMediaOverlay(boolean isMediaOverlay) {
        // Not applicable for TextureView
    }

    public void setZOrderOnTop(boolean onTop) {
        // Not applicable for TextureView
    }
}
