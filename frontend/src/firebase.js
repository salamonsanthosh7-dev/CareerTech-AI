import { initializeApp } from "firebase/app";
import { getAuth, GoogleAuthProvider } from "firebase/auth";

const firebaseConfig = {
  apiKey: "AIzaSyA_dbzAJx3ertBXJmePy7-zEo1cxeCc-xs",
  authDomain: "careertech-ai.firebaseapp.com",
  projectId: "careertech-ai",
  storageBucket: "careertech-ai.firebasestorage.app",
  messagingSenderId: "697881706575",
  appId: "1:697881706575:web:ac36561684fbeb6bbe2a3a"
};

const app = initializeApp(firebaseConfig);
export const auth = getAuth(app);
export const googleProvider = new GoogleAuthProvider();
