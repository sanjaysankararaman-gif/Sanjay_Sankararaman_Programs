using System.Collections;
using UnityEngine;
using UnityEngine.Video;

public class WarpVideoEffect : MonoBehaviour
{
    public ShipTravel travel;          // the ShipTravel on SpaceShip
    public Camera cam;                 // Main Camera
    public VideoPlayer player;         // the VideoPlayer on WarpScreen
    public Renderer screen;            // the Mesh Renderer on WarpScreen

    [Header("Layers (must match Tags and Layers names)")]
    public string shipLayer = "Ship";
    public string warpLayer = "WarpVideo";

    // True from the start of a warp until the video has finished. The lever follows this.
    public bool WarpSequenceActive => travel.state != ShipTravel.State.Free || finishing;

    // True once the clip has played all the way through. ShipTravel waits for this before it lets go of the warp.
    public bool VideoFinished { get; private set; }

    ShipTravel.State lastState;
    CameraClearFlags savedClear;
    LayerMask savedMask;
    bool saved;
    bool finishing;
    Coroutine videoRoutine;

    void Start()
    {
        lastState = travel.state;
        screen.enabled = false;
        player.Stop();
    }

    void Update()
    {
        ShipTravel.State now = travel.state;
        if (now == lastState) return;

        if (now == ShipTravel.State.Warping) BeginWarp();
        else if (lastState == ShipTravel.State.Warping) EndWarp();

        lastState = now;
    }

    void BeginWarp()
    {
        // A new warp can start while the last video is still finishing
        if (videoRoutine != null) StopCoroutine(videoRoutine);

        finishing = true;
        VideoFinished = false;

        if (!saved)
        {
            savedClear = cam.clearFlags;
            savedMask = cam.cullingMask;
            saved = true;
        }

        // Blank background, and draw only the cockpit and the video screen
        cam.clearFlags = CameraClearFlags.SolidColor;
        cam.backgroundColor = Color.black;
        cam.cullingMask = LayerMask.GetMask(shipLayer, warpLayer);

        screen.enabled = true;
        player.time = 0;
        player.Play();

        videoRoutine = StartCoroutine(WaitForVideoToEnd());
    }

    void EndWarp()
    {
        // The ship has left the warp state, which only happens after the video has finished.
        // Restore the normal view: skybox, planets, galaxy and everything else.
        if (videoRoutine != null)
        {
            StopCoroutine(videoRoutine);
            videoRoutine = null;
        }

        player.Stop();
        screen.enabled = false;
        cam.clearFlags = savedClear;
        cam.cullingMask = savedMask;
        finishing = false;
        VideoFinished = false;
    }

    IEnumerator WaitForVideoToEnd()
    {
        // Wait up to three seconds for the clip to start, so a missing clip can't hang the warp
        float waited = 0f;
        while (!player.isPlaying && waited < 3f)
        {
            waited += Time.deltaTime;
            yield return null;
        }

        // Then wait for the whole clip to play out
        while (player.isPlaying)
            yield return null;

        VideoFinished = true;
        finishing = false;
        videoRoutine = null;
    }
}