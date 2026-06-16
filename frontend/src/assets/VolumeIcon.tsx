import type { SVGProps } from 'react';

export const VolumeIcon = (props: SVGProps<SVGSVGElement>) => (
    <svg 
        viewBox="0 0 24 24" 
        fill="none" 
        stroke="currentColor" 
        strokeWidth="2" 
        strokeLinecap="round" 
        strokeLinejoin="round"
        xmlns="http://www.w3.org/2000/svg"
        {...props}
    >
        <path d="M11 5L6 9H2v6h4l5 4V5z" />
        <path d="M19 9a5 5 0 0 1 0 6" />
        <path d="M16 7a9 9 0 0 1 0 10" />
    </svg>
);
