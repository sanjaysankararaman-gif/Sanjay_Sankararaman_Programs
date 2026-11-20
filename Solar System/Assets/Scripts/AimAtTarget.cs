using UnityEngine;

public class AimAtTarget : MonoBehaviour
{
    public Transform target;        // the Galaxy object
    public bool aimOnStart = true;  // also aims when you press Play

    void Start()
    {
        if (aimOnStart) Aim();
    }

    [ContextMenu("Aim At Target")]
    void Aim()
    {
        if (target == null) { Debug.LogWarning("AimAtTarget: no target assigned"); return; }
        transform.LookAt(target);
    }

   void OnDrawGizmosSelected()
    {
        Vector3 tip = transform.position + transform.forward * 40f;
        Gizmos.color = Color.green;
        Gizmos.DrawLine(transform.position, tip);
        Gizmos.DrawWireSphere(tip, 3f);          // a green ball 40 units ahead of the ship

        if (target != null)
        {
            Gizmos.color = Color.red;
            Gizmos.DrawLine(transform.position, target.position);
        }
    }
}