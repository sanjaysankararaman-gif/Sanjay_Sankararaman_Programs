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

    ShipTravel.State lastState;
    CameraClearFlags savedClear;
    LayerMask savedMask;
    bool saved;
    Coroutine finishRoutine;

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
        // A new warp can start while the last video is still playing
        if (finishRoutine != null)
        {
            StopCoroutine(finishRoutine);
            finishRoutine = null;
        }

        if (!saved)
        {
            savedClear = cam.clearFlags;
            savedMask = cam.cullingMask;
            saved = true;
        }

        cam.clearFlags = CameraClearFlags.SolidColor;
        cam.backgroundColor = Color.black;
        cam.cullingMask = LayerMask.GetMask(shipLayer, warpLayer);

        screen.enabled = true;
        player.time = 0;
        player.Play();
    }

    void EndWarp()
    {
        // Don't stop the video here. Let it finish, then clean up.
        finishRoutine = StartCoroutine(FinishVideo());
    }

    IEnumerator FinishVideo()
    {
        // Give the player a frame to start, then wait until the clip ends
        yield return null;
        while (player.isPlaying) yield return null;

        player.Stop();
        screen.enabled = false;

        // Restore the normal view, with the skybox and every object
        cam.clearFlags = savedClear;
        cam.cullingMask = savedMask;
        finishRoutine = null;
    }
}