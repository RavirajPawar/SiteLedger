# SiteLedger — Production Firestore Security Rules

To ensure security for SiteLedger on Firebase Cloud Firestore (Spark Free Tier), configure the following production security rules in the Firebase Console:

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {

    // Helper function to check if request is from an authenticated user
    function isAuthenticated() {
      return request.auth != null;
    }

    // Projects collection rules
    match /projects/{projectId} {
      allow read, write: if isAuthenticated();

      // Transactions sub-collection rules
      match /transactions/{txnId} {
        allow read, write: if isAuthenticated();
      }
    }
  }
}
```

### Security Architecture & Compliance Notes
1. **Invite-Only Access:** Accounts are created by the admin in Firebase Auth Console.
2. **Authenticated Access:** Unauthenticated requests are rejected at the database level (`request.auth != null`).
3. **Sub-collection Isolation:** Transactions are scoped under `projects/{projectId}/transactions/{txnId}` and inherit authentication requirements.
4. **Offline Persistence:** Firestore local cache is enabled on the client side, allowing seamless offline creation, updates, and reads while preserving security rules on sync.
