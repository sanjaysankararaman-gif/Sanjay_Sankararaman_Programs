using System.Collections;
using UnityEngine;
using UnityEngine.Events;

public class ShipGuard : MonoBehaviour
{
    [Header("Sizes")]
    public float shipRadius = 0.1f;     // half the pod's width
    public float safeGap = 0.5f;        // distance from a body's surface to the safe spot

    [Header("Warning and recovery")]
    public GameObject warningPanel;     // optional
    public float warningTime = 2f;
    public UnityEvent onBlocked;

    Destination[] bodies;               // every body with a Destination script
    Destination hazard;                 // the body we bumped into
    Vector3 hazardOffset;               // from that body's centre to the safe spot
    bool recovering;
    Coroutine warningRoutine;
    ShipTravel travel;                  // found automatically on this same object

    // True while the ship is in warp. Warp ignores the guard completely.
    bool Warping => travel != null && travel.state == ShipTravel.State.Warping;

    void Awake()
    {
        travel = GetComponent<ShipTravel>();
    }

    void Start()
    {
        bodies = FindObjectsByType<Destination>(FindObjectsInactive.Exclude);
        if (warningPanel != null) warningPanel.SetActive(false);
    }

    void Update()
    {
        if (Warping)
        {
            StopRecovery();
            return;
        }
        if (recovering) return;

        // Catches a body moving into the ship, e.g. while riding along with Earth
        foreach (var b in bodies)
        {
            GetBody(b, out Vector3 centre, out float radius);
            if (Vector3.Distance(transform.position, centre) < radius + shipRadius)
            {
                Block(b, transform.position - centre);
                return;
            }
        }
    }

    // Called by SpacecraftMove each frame. Returns how far the ship may move.
    public Vector3 SafeDelta(Vector3 delta)
    {
        if (Warping) return delta;
        if (recovering || delta.sqrMagnitude < 1e-8f) return Vector3.zero;

        Vector3 from = transform.position;
        Vector3 to = from + delta;

        foreach (var b in bodies)
        {
            GetBody(b, out Vector3 centre, out float radius);
            if (DistanceToSegment(centre, from, to) < radius + shipRadius)
            {
                Block(b, from - centre);
                return Vector3.zero;
            }
        }
        return delta;
    }

    void Block(Destination body, Vector3 awayFromBody)
    {
        if (recovering || Warping) return;

        if (awayFromBody.sqrMagnitude < 1e-6f) awayFromBody = -transform.forward;
        awayFromBody.Normalize();

        GetBody(body, out Vector3 centre, out float radius);
        hazard = body;
        hazardOffset = awayFromBody * (radius + safeGap);

        onBlocked.Invoke();
        Debug.LogWarning("Collision risk with " + body.displayName + ". Returning to a safe position.");

        if (warningPanel != null)
        {
            if (warningRoutine != null) StopCoroutine(warningRoutine);
            warningRoutine = StartCoroutine(ShowWarning());
        }
        StartCoroutine(Recover());
    }

    // Stops any glide in progress. Used when a warp starts.
    void StopRecovery()
    {
        if (!recovering && warningRoutine == null) return;
        StopAllCoroutines();
        recovering = false;
        if (warningPanel != null) warningPanel.SetActive(false);
        warningRoutine = null;
    }

    IEnumerator ShowWarning()
    {
        warningPanel.SetActive(true);
        yield return new WaitForSeconds(warningTime);
        warningPanel.SetActive(false);
        warningRoutine = null;
    }

    IEnumerator Recover()
    {
        recovering = true;
        float elapsed = 0f;

        // Glide to the safe spot. The target follows the body as it moves.
        while (elapsed < 6f && hazard != null && !Warping)
        {
            elapsed += Time.deltaTime;
            GetBody(hazard, out Vector3 centre, out _);
            Vector3 target = centre + hazardOffset;
            if (Vector3.Distance(transform.position, target) < 0.005f) break;

            transform.position = Vector3.Lerp(transform.position, target, 1f - Mathf.Exp(-3f * Time.deltaTime));
            yield return null;
        }

        recovering = false;
    }

    // Reads a body's current centre and radius from its Sphere Collider and scale
    public static void GetBody(Destination b, out Vector3 centre, out float radius)
    {
        Transform t = b.transform;
        SphereCollider sc = b.GetComponent<SphereCollider>();
        if (sc != null)
        {
            centre = t.TransformPoint(sc.center);
            radius = sc.radius * Mathf.Max(t.lossyScale.x, Mathf.Max(t.lossyScale.y, t.lossyScale.z));
        }
        else
        {
            centre = t.position;
            radius = 0.5f;   // fallback for a body with no Sphere Collider
        }
    }

    // Shortest distance from point p to the line segment a-b
    static float DistanceToSegment(Vector3 p, Vector3 a, Vector3 b)
    {
        Vector3 ab = b - a;
        float lenSq = ab.sqrMagnitude;
        float t = lenSq < 1e-8f ? 0f : Mathf.Clamp01(Vector3.Dot(p - a, ab) / lenSq);
        return Vector3.Distance(p, a + ab * t);
    }
}