using UnityEngine;
using UnityEngine.Events;
using UnityEngine.InputSystem;

public class ShipTravel : MonoBehaviour
{
    public enum State { Free, Aligning, Warping }

    [Header("Start")]
    public Transform startBody;            // drag Earth here
    public float startDistance = 0.8f;     // how far from Earth's centre the ship starts

    [Header("Warp")]
    [Header("Warp")]
    public SpacecraftMove manualControl;   // the SpacecraftMove on this same object
    public ShipGuard guard;                // the ShipGuard on this same object
    public WarpVideoEffect videoSync;      // the WarpVideoEffect, so the warp waits for the video
    public float warpUnitsPerSecond = 150f;
    public float minWarpTime = 4f;
    public float maxWarpTime = 10f;
    public float alignTurnSpeed = 45f;     // degrees per second while lining up
    public float alignTolerance = 3f;      // degrees
    public float maxAlignTime = 3f;        // safety net: warp anyway after this long
    
    [Header("Testing without VR: keys 1-9 pick, Enter engages, Backspace cancels")]
    public Destination[] quickList;

    [Header("Events (for effects and title cards later)")]
    public UnityEvent onWarpStart;
    public UnityEvent onArrived;

    public State state = State.Free;
    public Destination destination { get; private set; }

    Transform anchor;                      // the body the ship rides along with
    Vector3 anchorLast;
    Vector3 warpStart, approachDir;
    float warpDuration, warpTime;
    float arrivalStop;                     // the real stop distance used for this warp
    float alignTime;

    void Start()
    {
        if (startBody != null)
        {
            Vector3 offset = new Vector3(0f, 0.3f, -1f).normalized * startDistance;
            transform.position = startBody.position + offset;
            transform.rotation = Quaternion.LookRotation(startBody.position - transform.position);
            SetAnchor(startBody);
        }
        Debug.Log("ShipTravel start. startBody=" + (startBody != null ? startBody.name : "NONE") + ", position=" + transform.position);
    }

    public void SetDestination(Destination d)
    {
        if (state != State.Free) return;
        destination = d;
    }

    public void EngageWarp()
    {
        if (state != State.Free || destination == null) return;
        alignTime = 0f;
        state = State.Aligning;
        if (manualControl != null) manualControl.enabled = false;
    }

    public void CancelWarp()
    {
        state = State.Free;
        if (guard != null) guard.enabled = true;
        if (manualControl != null) manualControl.enabled = true;
    }

    void SetAnchor(Transform t)
    {
        anchor = t;
        anchorLast = t.position;
    }

    void FollowAnchor()
    {
        if (anchor == null) return;
        transform.position += anchor.position - anchorLast;
        anchorLast = anchor.position;
    }

    void Update()
    {
        Keyboard kb = Keyboard.current;
        if (kb == null) return;

        for (int i = 0; i < quickList.Length && i < 9; i++)
            if (kb[(Key)((int)Key.Digit1 + i)].wasPressedThisFrame) SetDestination(quickList[i]);

        if (kb.enterKey.wasPressedThisFrame) EngageWarp();
        if (kb.backspaceKey.wasPressedThisFrame) CancelWarp();
    }

    // LateUpdate runs after the planets have moved this frame
    void LateUpdate()
    {
        if (state == State.Free) FollowAnchor();
        else if (state == State.Aligning) Align();
        else Warp();
    }

    void Align()
    {
        FollowAnchor();
        alignTime += Time.deltaTime;

        Vector3 toTarget = destination.transform.position - transform.position;
        if (toTarget.sqrMagnitude < 0.0001f || alignTime > maxAlignTime) { StartWarp(); return; }

        Quaternion goal = Quaternion.LookRotation(toTarget);
        transform.rotation = Quaternion.RotateTowards(transform.rotation, goal, alignTurnSpeed * Time.deltaTime);
        if (Quaternion.Angle(transform.rotation, goal) < alignTolerance) StartWarp();
    }

    void StartWarp()
    {
        anchor = null;
        warpStart = transform.position;

        // Park outside the guard's boundary, never inside it
        arrivalStop = destination.stopDistance;
        if (guard != null)
        {
            ShipGuard.GetBody(destination, out _, out float bodyRadius);
            arrivalStop = Mathf.Max(arrivalStop, bodyRadius + guard.shipRadius + guard.safeGap);
        }

        approachDir = (warpStart - destination.transform.position).normalized;
        float distance = Vector3.Distance(warpStart, destination.transform.position) - arrivalStop;
        warpDuration = Mathf.Clamp(distance / warpUnitsPerSecond, minWarpTime, maxWarpTime);
        warpTime = 0f;

        state = State.Warping;
        if (guard != null) guard.enabled = false;   // warp ignores collisions by design
        onWarpStart.Invoke();
    }

    void Warp()
    {
        warpTime += Time.deltaTime;
        float t = Mathf.Clamp01(warpTime / warpDuration);
        float eased = Mathf.SmoothStep(0f, 1f, t);

        // the end point follows the moving body, so we arrive exactly at it
        Vector3 end = destination.transform.position + approachDir * arrivalStop;
        transform.position = Vector3.Lerp(warpStart, end, eased);

        Vector3 look = destination.transform.position - transform.position;
        if (look.sqrMagnitude > 0.0001f)
        {
            Quaternion goal = Quaternion.LookRotation(look);
            transform.rotation = Quaternion.RotateTowards(transform.rotation, goal, 90f * Time.deltaTime);
        }

        if (t >= 1f && (videoSync == null || videoSync.VideoFinished)) Arrive();    
    }

    void Arrive()
    {
        state = State.Free;
        SetAnchor(destination.transform);
        if (guard != null) guard.enabled = true;
        if (manualControl != null) manualControl.enabled = true;
        Debug.Log("Arrived at " + destination.displayName);
        onArrived.Invoke();
    }
}